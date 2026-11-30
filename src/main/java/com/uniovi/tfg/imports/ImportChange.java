package com.uniovi.tfg.imports;

import java.io.Serializable;

public class ImportChange implements Serializable {

    private static final long serialVersionUID = 1L;

    private ImportRow row;
    private ImportChangeType type;
    private String oldGroups;
    private String newGroups;

    public ImportChange(ImportRow row, ImportChangeType type, String oldGroups,
            String newGroups) {
        this.row = row;
        this.type = type;
        this.oldGroups = oldGroups;
        this.newGroups = newGroups;
    }

    public ImportRow getRow() {
        return row;
    }

    public ImportChangeType getType() {
        return type;
    }

    public String getOldGroups() {
        return oldGroups;
    }

    public String getNewGroups() {
        return newGroups;
    }

}
