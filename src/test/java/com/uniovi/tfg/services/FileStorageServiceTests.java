package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.uniovi.tfg.entities.DocumentFormat;
import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.StoredFilesRepository;

@SpringBootTest
class FileStorageServiceTests {

    private static final String PDF_CONTENT = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n";

    private static final byte[] PNG_CONTENT = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A,
            0x0A, 0, 0, 0, 1, 2, 3 };

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private StoredFilesRepository storedFilesRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private User professor;

    private final List<StoredFile> storedFiles = new ArrayList<>();

    // Se prueba el almacenamiento privado de archivos

    @BeforeEach
    void createData() {
        User user = new User("profesor.archivos", "Profesor", "De Archivos",
                "profesor.archivos@uniovi.es");
        user.setPassword("ClaveArchivos2026");
        professor = usersService.createProfessor(user);
    }

    @AfterEach
    void deleteData() {
        for (StoredFile storedFile : storedFiles) {
            fileStorageService.delete(storedFile);
        }
        storedFiles.clear();
        if (professor != null) {
            usersService.deleteUser(professor, null);
        }
    }

    @Test
    void pdfIsStored() throws IOException {
        byte[] content = PDF_CONTENT.getBytes(StandardCharsets.UTF_8);

        StoredFile storedFile = store(content, "apuntes.pdf",
                FileStorageService.MATERIAL_FORMATS);

        assertEquals(DocumentFormat.PDF, storedFile.getFormat());
        assertNotEquals("apuntes.pdf", storedFile.getStorageKey());
        assertNotNull(storedFile.getId());
        Resource resource = fileStorageService.getResource(storedFile);
        assertNotNull(resource);
        try (InputStream input = resource.getInputStream()) {
            assertArrayEquals(content, input.readAllBytes());
        }
    }

    @Test
    void plainTextWithPdfNameIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "apuntes.pdf", "application/pdf",
                "Esto no es un PDF".getBytes(StandardCharsets.UTF_8));

        assertThrows(StorageException.class,
                () -> fileStorageService.store(file, FileStorageService.MATERIAL_FORMATS, professor));
    }

    @Test
    void pdfWithoutEndMarkerIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "roto.pdf", "application/pdf",
                "%PDF-1.4\n1 0 obj\n<<>>\n".getBytes(StandardCharsets.UTF_8));

        assertThrows(StorageException.class,
                () -> fileStorageService.store(file, FileStorageService.MATERIAL_FORMATS, professor));
    }

    @Test
    void docxIsDetectedByContent() throws IOException {
        StoredFile storedFile = store(zipWithEntry("word/document.xml"), "tema.docx",
                FileStorageService.MATERIAL_FORMATS);

        assertEquals(DocumentFormat.DOCX, storedFile.getFormat());
    }

    @Test
    void zipWithoutOfficeEntryIsRejected() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "datos.docx",
                "application/octet-stream", zipWithEntry("a.txt"));

        assertThrows(StorageException.class,
                () -> fileStorageService.store(file, FileStorageService.MATERIAL_FORMATS, professor));
    }

    @Test
    void pngIsRejectedAsMaterialAndAcceptedAsScan() {
        MockMultipartFile file = new MockMultipartFile("file", "escaneo.png", "image/png",
                PNG_CONTENT);

        assertThrows(StorageException.class,
                () -> fileStorageService.store(file, FileStorageService.MATERIAL_FORMATS, professor));

        StoredFile storedFile = fileStorageService.store(file, FileStorageService.SCAN_FORMATS,
                professor);
        storedFiles.add(storedFile);
        assertEquals(DocumentFormat.PNG, storedFile.getFormat());
    }

    @Test
    void emptyFileIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "vacio.pdf", "application/pdf",
                new byte[0]);

        StorageException exception = assertThrows(StorageException.class,
                () -> fileStorageService.store(file, FileStorageService.MATERIAL_FORMATS, professor));
        assertEquals("El archivo está vacío.", exception.getMessage());
    }

    @Test
    void fileOverTheLimitIsRejected() {
        byte[] content = new byte[25 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile("file", "grande.pdf", "application/pdf",
                content);

        StorageException exception = assertThrows(StorageException.class,
                () -> fileStorageService.store(file, FileStorageService.MATERIAL_FORMATS, professor));
        assertEquals("El archivo ocupa más de 25 MiB, que es el tamaño máximo.",
                exception.getMessage());
    }

    @Test
    void originalNameIsCleaned() throws IOException {
        StoredFile storedFile = store(PDF_CONTENT.getBytes(StandardCharsets.UTF_8),
                "../../carpeta\\notas.pdf", FileStorageService.MATERIAL_FORMATS);

        assertEquals("notas.pdf", storedFile.getOriginalName());
    }

    @Test
    void storedFileIsRemovedWhenTransactionRollsBack() throws IOException {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        String[] storageKey = new String[1];
        transactionTemplate.executeWithoutResult(status -> {
            MockMultipartFile file = new MockMultipartFile("file", "rollback.pdf",
                    "application/pdf", PDF_CONTENT.getBytes(StandardCharsets.UTF_8));
            StoredFile stored = fileStorageService.store(file,
                    FileStorageService.MATERIAL_FORMATS, professor);
            storageKey[0] = stored.getStorageKey();
            status.setRollbackOnly();
        });

        Path path = Path.of("target/test-uploads").toAbsolutePath().resolve(storageKey[0]);
        assertFalse(Files.exists(path));
        assertEquals(0, storedFilesRepository.countByUploadedBy(professor));
    }

    @Test
    void formatsTextListsNamesInEnumOrder() {
        assertEquals("PDF, Word, PowerPoint o Excel",
                fileStorageService.getFormatsText(FileStorageService.MATERIAL_FORMATS));
    }

    private StoredFile store(byte[] content, String name, Set<DocumentFormat> formats)
            throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", name,
                "application/octet-stream", content);
        StoredFile storedFile = fileStorageService.store(file, formats, professor);
        storedFiles.add(storedFile);
        return storedFile;
    }

    private byte[] zipWithEntry(String entryName) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry(entryName));
            zip.write("contenido".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return output.toByteArray();
    }

}
