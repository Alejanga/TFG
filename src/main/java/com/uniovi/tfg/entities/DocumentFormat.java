package com.uniovi.tfg.entities;

public enum DocumentFormat {

    PDF("PDF", "application/pdf", "pdf"),
    DOCX("Word", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx"),
    PPTX("PowerPoint", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "pptx"),
    XLSX("Excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx"),
    JPEG("JPEG", "image/jpeg", "jpg"),
    PNG("PNG", "image/png", "png");

    private final String name;
    private final String contentType;
    private final String extension;

    DocumentFormat(String name, String contentType, String extension) {
        this.name = name;
        this.contentType = contentType;
        this.extension = extension;
    }

    public String getName() {
        return name;
    }

    public String getContentType() {
        return contentType;
    }

    public String getExtension() {
        return extension;
    }

}
