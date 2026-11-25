package com.passport.lds.parser;

import com.passport.lds.model.DG12Info;
import java.nio.file.Files;
import java.nio.file.Paths;

public class TestDG12 {
    public static void main(String[] args) throws Exception {
        // 读取 release/dg12.bin 文件
        byte[] data = Files.readAllBytes(Paths.get("release/dg12.bin"));

        // 解析
        DG12Info info = DG12Parser.parse(data);

        // 输出结果
        System.out.println("Issuing Authority: " + info.getIssuingAuthority());
        System.out.println("Full Info: " + info);
    }
}