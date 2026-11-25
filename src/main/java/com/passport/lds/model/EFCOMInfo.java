package com.passport.lds.model;

import com.passport.enhanced.DGType;

import java.util.List;

/**
 * EF.COM data model.
 * Contains LDS version, Unicode version, and list of present DG tags.
 */
public class EFCOMInfo {
    private String ldsVersion;
    private String unicodeVersion;
    private List<Integer> presentTags;

    public EFCOMInfo() {}

    public EFCOMInfo(String ldsVersion, String unicodeVersion, List<Integer> presentTags) {
        this.ldsVersion = ldsVersion;
        this.unicodeVersion = unicodeVersion;
        this.presentTags = presentTags;
    }

    public String getLdsVersion() { return ldsVersion; }
    public void setLdsVersion(String ldsVersion) { this.ldsVersion = ldsVersion; }

    public String getUnicodeVersion() { return unicodeVersion; }
    public void setUnicodeVersion(String unicodeVersion) { this.unicodeVersion = unicodeVersion; }

    public List<Integer> getPresentTags() { return presentTags; }
    public void setPresentTags(List<Integer> presentTags) { this.presentTags = presentTags; }

    public String getTagDescription(int tag) {
        DGType type = DGType.fromLdsTag(tag);
        return type == null ? String.format("Unknown (0x%02X)", tag) : type.getDisplayName();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("LDS Version: ").append(ldsVersion).append("\n");
        sb.append("Unicode Version: ").append(unicodeVersion).append("\n");
        sb.append("Present Tags: ");
        for (int i = 0; i < presentTags.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(String.format("0x%02X", presentTags.get(i)));
        }
        return sb.toString();
    }
}
