package com.passport.lds.model;
public class DG11Info {
    private String chineseName;
    private String pinyinName;
    public String getChineseName() { return chineseName; }
    public void setChineseName(String chineseName) { this.chineseName = chineseName; }
    public String getPinyinName() { return pinyinName; }
    public void setPinyinName(String pinyinName) { this.pinyinName = pinyinName; }
    @Override
    public String toString() {
        return "DG11Info{" +
                "chineseName='" + chineseName + '\'' +
                ", pinyinName='" + pinyinName + '\'' +
                '}';
    }
}
