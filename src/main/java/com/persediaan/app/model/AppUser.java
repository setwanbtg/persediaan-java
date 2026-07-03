package com.persediaan.app.model;

public class AppUser {
    private Integer id;
    private String username;
    private String passwordHash;
    private String namaLengkap;
    private String role; // "admin" atau "operator"
    private boolean active;

    public AppUser() {
    }

    public AppUser(Integer id, String username, String passwordHash, String namaLengkap, String role, boolean active) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.namaLengkap = namaLengkap;
        this.role = role;
        this.active = active;
    }

    public boolean isAdmin() {
        return "admin".equals(role);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getNamaLengkap() { return namaLengkap; }
    public void setNamaLengkap(String namaLengkap) { this.namaLengkap = namaLengkap; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
