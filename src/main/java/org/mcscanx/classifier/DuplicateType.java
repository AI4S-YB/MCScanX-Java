package org.mcscanx.classifier;

public enum DuplicateType {
    SINGLETON(0, "singleton"),
    DISPERSED(1, "dispersed"),
    PROXIMAL(2, "proximal"),
    TANDEM(3, "tandem"),
    SEGMENTAL(4, "segmental");
    
    private final int code;
    private final String description;
    
    DuplicateType(int code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public int getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static DuplicateType fromCode(int code) {
        for (DuplicateType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown duplicate type code: " + code);
    }
    
    @Override
    public String toString() {
        return description;
    }
}