package com.passport.lds.model;
public class DG12Info {
    private String issuingAuthority;
    public String getIssuingAuthority() { return issuingAuthority; }
    public void setIssuingAuthority(String issuingAuthority) { this.issuingAuthority = issuingAuthority; }
    @Override
    public String toString() {
        return "DG12Info{" +
                "issuingAuthority='" + issuingAuthority + '\'' +
                '}';
    }
}
