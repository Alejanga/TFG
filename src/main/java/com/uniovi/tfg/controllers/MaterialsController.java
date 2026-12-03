package com.uniovi.tfg.controllers;

import java.net.URI;
import java.security.Principal;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.MaterialVersion;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.FileStorageService;
import com.uniovi.tfg.services.MaterialsService;
import com.uniovi.tfg.services.StorageException;
import com.uniovi.tfg.validators.MaterialFormValidator;

import jakarta.servlet.http.HttpSession;

@Controller
public class MaterialsController {

    private final MaterialsService materialsService;
    private final MaterialFormValidator materialFormValidator;
    private final CourseAccessService courseAccessService;
    private final FileStorageService fileStorageService;

    public MaterialsController(MaterialsService materialsService,
            MaterialFormValidator materialFormValidator,
            CourseAccessService courseAccessService, FileStorageService fileStorageService) {
        this.materialsService = materialsService;
        this.materialFormValidator = materialFormValidator;
        this.courseAccessService = courseAccessService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/material/list")
    public String list(@RequestParam(required = false) String searchText,
            @RequestParam(required = false) String type, Pageable pageable, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        MaterialType materialType = parseType(type);
        Page<Material> page = materialsService.searchMaterials(academicYear, searchText,
                materialType, pageable);
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("materialsList", page.getContent());
        model.addAttribute("page", page);
        model.addAttribute("searchText", searchText);
        model.addAttribute("type", materialType == null ? null : materialType.name());
        model.addAttribute("typesList", MaterialType.values());
        model.addAttribute("totalMaterials", materialsService.countMaterials(academicYear));
        return "material/list";
    }

    @GetMapping("/material/add")
    public String add(HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("material", new Material());
        addFormAttributes(model);
        return "material/add";
    }

    @PostMapping("/material/add")
    public String add(@ModelAttribute("material") Material material, BindingResult result,
            @RequestParam("file") MultipartFile file, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        material.setAcademicYear(academicYear);
        materialFormValidator.validate(material, result);
        if (result.hasErrors()) {
            model.addAttribute("academicYear", academicYear);
            addFormAttributes(model);
            return "material/add";
        }
        Material saved;
        try {
            saved = materialsService.addMaterial(material, academicYear, file, user);
        } catch (StorageException e) {
            model.addAttribute("academicYear", academicYear);
            model.addAttribute("fileError", e.getMessage());
            addFormAttributes(model);
            return "material/add";
        }
        redirectAttributes.addFlashAttribute("message", "Material incorporado.");
        return "redirect:/material/details/" + saved.getId();
    }

    @GetMapping("/material/details/{id}")
    public String details(@PathVariable Long id,
            @RequestParam(required = false) Integer unavailable, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Material material = materialsService.getMaterial(id);
        if (material == null
                || !material.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("material", material);
        model.addAttribute("versionsList", materialsService.getVersions(material));
        model.addAttribute("unavailable", unavailable);
        return "material/details";
    }

    @GetMapping("/material/download/{id}/{number}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable int number,
            Principal principal) {
        User user = courseAccessService.getCurrentUser(principal);
        Material material = materialsService.getMaterial(id);
        if (material == null
                || !courseAccessService.canAccessCourse(user, material.getAcademicYear())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        MaterialVersion version = materialsService.getVersion(material, number);
        if (version == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ResponseEntity<Resource> response = fileStorageService.getDownload(version.getFile());
        if (response == null) {
            URI location = URI.create("/material/details/" + id + "?unavailable=" + number);
            return ResponseEntity.status(HttpStatus.FOUND).location(location).build();
        }
        return response;
    }

    @GetMapping("/material/edit/{id}")
    public String edit(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Material material = materialsService.getMaterial(id);
        if (material == null
                || !material.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("material", material);
        model.addAttribute("typesList", MaterialType.values());
        return "material/edit";
    }

    @PostMapping("/material/edit/{id}")
    public String edit(@PathVariable Long id, @ModelAttribute("material") Material material,
            BindingResult result, HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Material stored = materialsService.getMaterial(id);
        if (stored == null
                || !stored.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        material.setId(id);
        material.setAcademicYear(stored.getAcademicYear());
        materialFormValidator.validate(material, result);
        if (result.hasErrors()) {
            model.addAttribute("typesList", MaterialType.values());
            return "material/edit";
        }
        if (!materialsService.updateMaterial(id, material)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha modificado este material mientras lo editabas. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/material/edit/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Material actualizado.");
        return "redirect:/material/details/" + id;
    }

    @GetMapping("/material/version/{id}")
    public String version(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Material material = materialsService.getMaterial(id);
        if (material == null
                || !material.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("material", material);
        addFormAttributes(model);
        return "material/version";
    }

    @PostMapping("/material/version/{id}")
    public String version(@PathVariable Long id, @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String comment, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Material material = materialsService.getMaterial(id);
        if (material == null
                || !material.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        String trimmedComment = comment == null ? null : comment.trim();
        if (trimmedComment != null && trimmedComment.length() > 1000) {
            model.addAttribute("material", material);
            model.addAttribute("comment", comment);
            model.addAttribute("commentError",
                    "El comentario no puede superar los 1000 caracteres.");
            addFormAttributes(model);
            return "material/version";
        }
        MaterialVersion version;
        try {
            version = materialsService.addVersion(material, file, comment, user);
        } catch (StorageException e) {
            model.addAttribute("material", material);
            model.addAttribute("comment", comment);
            model.addAttribute("fileError", e.getMessage());
            addFormAttributes(model);
            return "material/version";
        }
        redirectAttributes.addFlashAttribute("message",
                "Versión " + version.getNumber() + " añadida.");
        return "redirect:/material/details/" + id;
    }

    @GetMapping("/material/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Material material = materialsService.getMaterial(id);
        if (material == null
                || !material.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("material", material);
        model.addAttribute("versionsCount", materialsService.getVersions(material).size());
        model.addAttribute("deleteError", materialsService.getDeleteError(material));
        return "material/delete";
    }

    @PostMapping("/material/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Material material = materialsService.getMaterial(id);
        if (material == null
                || !material.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!materialsService.deleteMaterial(material)) {
            redirectAttributes.addFlashAttribute("error",
                    materialsService.getDeleteError(material));
            return "redirect:/material/details/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Material eliminado.");
        return "redirect:/material/list";
    }

    private void addFormAttributes(Model model) {
        model.addAttribute("typesList", MaterialType.values());
        model.addAttribute("maxFileSize", fileStorageService.getMaxFileSize());
        model.addAttribute("maxFileSizeText", fileStorageService.getMaxFileSizeText());
        model.addAttribute("formatsText",
                fileStorageService.getFormatsText(FileStorageService.MATERIAL_FORMATS));
    }

    private MaterialType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return MaterialType.valueOf(type);
        } catch (IllegalArgumentException e) {
            // Un tipo desconocido se trata como si no se hubiera elegido ninguno
            return null;
        }
    }

}
