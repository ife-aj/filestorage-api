package com.ife.filestorage.dto;

public class renameRequest {
    private String newName;

    public renameRequest() {
    }

    public renameRequest(String newName) {
        this.newName = newName;
    }

    public String getNewName() {
        return newName;
    }

    public void setNewName(String newName) {
        this.newName = newName;
    }

}
