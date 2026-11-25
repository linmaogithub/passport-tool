package com.passport.lds.mrz.model;

public class MrzComponents {
    private String documentNumber;
    private String birthDate;
    private String expiryDate;
    private String rawMrz;
    private MrzType docType;

    public MrzComponents(String rawMrz, MrzType docType) {
        this.rawMrz = rawMrz;
        this.docType = docType;
    }

    public String getDocumentNumber() { return documentNumber; }
    public void setDocumentNumber(String documentNumber) { this.documentNumber = documentNumber; }
    public String getBirthDate() { return birthDate; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }
    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }
    public String getRawMrz() { return rawMrz; }
    public MrzType getDocType() { return docType; }

    @Override
    public String toString() {
        return "MrzComponents{" +
                "documentNumber='" + documentNumber + '\'' +
                ", birthDate='" + birthDate + '\'' +
                ", expiryDate='" + expiryDate + '\'' +
                ", docType=" + docType +
                '}';
    }
}
