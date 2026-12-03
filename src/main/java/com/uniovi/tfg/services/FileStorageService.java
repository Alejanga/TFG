package com.uniovi.tfg.services;

import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipFile;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import com.uniovi.tfg.entities.DocumentFormat;
import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.StoredFilesRepository;

@Service
public class FileStorageService {

    public static final Set<DocumentFormat> MATERIAL_FORMATS = EnumSet.of(DocumentFormat.PDF,
            DocumentFormat.DOCX, DocumentFormat.PPTX, DocumentFormat.XLSX);
    public static final Set<DocumentFormat> STATEMENT_FORMATS = EnumSet.of(DocumentFormat.PDF,
            DocumentFormat.DOCX);
    public static final Set<DocumentFormat> SCAN_FORMATS = EnumSet.of(DocumentFormat.PDF,
            DocumentFormat.JPEG, DocumentFormat.PNG);

    private final StoredFilesRepository storedFilesRepository;
    private final Path storageDir;
    private final DataSize maxFileSize;

    public FileStorageService(StoredFilesRepository storedFilesRepository,
            @Value("${app.storage.dir}") String storageDir,
            @Value("${app.storage.max-file-size}") DataSize maxFileSize) {
        this.storedFilesRepository = storedFilesRepository;
        this.storageDir = Path.of(storageDir).toAbsolutePath().normalize();
        this.maxFileSize = maxFileSize;
        try {
            Files.createDirectories(this.storageDir);
        } catch (IOException e) {
            throw new IllegalStateException("No se ha podido crear la carpeta de archivos.", e);
        }
    }

    public long getMaxFileSize() {
        return maxFileSize.toBytes();
    }

    public String getMaxFileSizeText() {
        return maxFileSize.toMegabytes() + " MiB";
    }

    public String getFormatsText(Set<DocumentFormat> formats) {
        List<String> names = new ArrayList<>();
        for (DocumentFormat format : DocumentFormat.values()) {
            if (formats != null && formats.contains(format)) {
                names.add(format.getName());
            }
        }
        if (names.isEmpty()) {
            return "";
        }
        if (names.size() == 1) {
            return names.get(0);
        }
        String last = names.remove(names.size() - 1);
        return String.join(", ", names) + " o " + last;
    }

    public DocumentFormat detectFormat(Path path) {
        if (path == null) {
            return null;
        }
        try {
            byte[] header = readHeader(path);
            if (startsWith(header, "%PDF-".getBytes(StandardCharsets.US_ASCII))) {
                return isCompletePdf(path) ? DocumentFormat.PDF : null;
            }
            if (startsWith(header, new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF })) {
                return DocumentFormat.JPEG;
            }
            if (startsWith(header, new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A,
                    0x0A })) {
                return DocumentFormat.PNG;
            }
            if (startsWith(header, new byte[] { 'P', 'K', 0x03, 0x04 })) {
                return detectZipFormat(path);
            }
            return null;
        } catch (IOException e) {
            return null;
        }
    }

    @Transactional
    public StoredFile store(MultipartFile file, Set<DocumentFormat> allowed, User user) {
        if (file == null
                || ((file.getOriginalFilename() == null || file.getOriginalFilename().isBlank())
                        && file.isEmpty())) {
            throw new StorageException("Selecciona un archivo.");
        }
        if (file.isEmpty()) {
            throw new StorageException("El archivo está vacío.");
        }
        if (file.getSize() > getMaxFileSize()) {
            throw new StorageException("El archivo ocupa más de " + getMaxFileSizeText()
                    + ", que es el tamaño máximo.");
        }
        String storageKey = UUID.randomUUID().toString();
        Path temporary = storageDir.resolve(storageKey + ".part");
        Path destination = storageDir.resolve(storageKey);
        DocumentFormat format;
        try (InputStream input = file.getInputStream()) {
            Files.copy(input, temporary);
        } catch (IOException e) {
            deleteQuietly(temporary);
            throw new StorageException("No se ha podido guardar el archivo. Inténtalo de nuevo.", e);
        }
        try {
            format = detectFormat(temporary);
            if (format == null || allowed == null || !allowed.contains(format)) {
                throw new StorageException("El contenido del archivo no es " + getFormatsText(allowed)
                        + " válido. Se comprueba el contenido, no solo la extensión.");
            }
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
        } catch (StorageException e) {
            deleteQuietly(temporary);
            throw e;
        } catch (IOException e) {
            deleteQuietly(temporary);
            throw new StorageException("No se ha podido guardar el archivo. Inténtalo de nuevo.", e);
        }
        StoredFile storedFile = new StoredFile(storageKey,
                cleanOriginalName(file.getOriginalFilename(), format), format, file.getSize(),
                LocalDateTime.now(), user);
        StoredFile saved = storedFilesRepository.save(storedFile);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // Si la operación no se completa no puede quedar el archivo suelto
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        deleteQuietly(destination);
                    }
                }
            });
        }
        return saved;
    }

    public Resource getResource(StoredFile storedFile) {
        Path path = resolvePath(storedFile);
        if (path == null || !Files.isRegularFile(path)) {
            return null;
        }
        return new FileSystemResource(path);
    }

    public ResponseEntity<Resource> getDownload(StoredFile storedFile) {
        Resource resource = getResource(storedFile);
        if (resource == null) {
            return null;
        }
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(storedFile.getOriginalName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedFile.getFormat().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentLength(storedFile.getSize())
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    @Transactional
    public void delete(StoredFile storedFile) {
        if (storedFile == null) {
            return;
        }
        Path path = resolvePath(storedFile);
        storedFilesRepository.delete(storedFile);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteQuietly(path);
                }
            });
        } else {
            deleteQuietly(path);
        }
    }

    private byte[] readHeader(Path path) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            return input.readNBytes(8);
        }
    }

    private boolean startsWith(byte[] bytes, byte[] prefix) {
        if (bytes == null || bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (bytes[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean isCompletePdf(Path path) {
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            long length = file.length();
            long start = Math.max(0, length - 1024);
            file.seek(start);
            byte[] tail = new byte[(int) (length - start)];
            file.readFully(tail);
            return new String(tail, StandardCharsets.ISO_8859_1).contains("%%EOF");
        } catch (IOException e) {
            return false;
        }
    }

    private DocumentFormat detectZipFormat(Path path) {
        try (ZipFile zipFile = new ZipFile(path.toFile())) {
            if (zipFile.getEntry("word/document.xml") != null) {
                return DocumentFormat.DOCX;
            }
            if (zipFile.getEntry("ppt/presentation.xml") != null) {
                return DocumentFormat.PPTX;
            }
            if (zipFile.getEntry("xl/workbook.xml") != null) {
                return DocumentFormat.XLSX;
            }
            return null;
        } catch (IOException e) {
            return null;
        }
    }

    private String cleanOriginalName(String originalName, DocumentFormat format) {
        String fallback = "archivo." + format.getExtension();
        if (originalName == null) {
            return fallback;
        }
        String name = originalName;
        int separator = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (separator >= 0) {
            name = name.substring(separator + 1);
        }
        StringBuilder cleaned = new StringBuilder();
        for (int i = 0; i < name.length() && cleaned.length() < 255; i++) {
            char character = name.charAt(i);
            if (!Character.isISOControl(character)) {
                cleaned.append(character);
            }
        }
        String result = cleaned.toString();
        return result.isEmpty() ? fallback : result;
    }

    private Path resolvePath(StoredFile storedFile) {
        if (storedFile == null || storedFile.getStorageKey() == null) {
            return null;
        }
        String storageKey = storedFile.getStorageKey();
        try {
            UUID uuid = UUID.fromString(storageKey);
            if (!uuid.toString().equals(storageKey)) {
                return null;
            }
        } catch (IllegalArgumentException e) {
            return null;
        }
        Path path = storageDir.resolve(storageKey).normalize();
        if (!path.startsWith(storageDir) || path.equals(storageDir)) {
            return null;
        }
        return path;
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            // El archivo se queda donde está; no hay nada más que hacer
        }
    }

}
