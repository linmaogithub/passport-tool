package com.passport.lds.parser;

import com.passport.lds.model.DG11Info;
import java.nio.file.Files;
import java.nio.file.Paths;

public class TestDG11 {
    public static void main(String[] args) throws Exception {
        // 读取 release/dg11.bin 文件
        byte[] data = Files.readAllBytes(Paths.get("release/dg11.bin"));

        // 解析
        DG11Info info = DG11Parser.parse(data);

        // 输出结果
        System.out.println("Chinese Name: " + info.getChineseName());
        System.out.println("Pinyin Name: " + info.getPinyinName());
        System.out.println("Full Info: " + info);
    }
}