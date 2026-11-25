package com.passport.lds;

import com.passport.lds.builder.DG15Builder;
import com.passport.lds.builder.SODBuilder;
import com.passport.lds.parser.DG15Parser;
import com.passport.lds.parser.SODParser;
import com.passport.lds.model.DG15Info;
import com.passport.lds.model.SODInfo;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class TestDG15SOD {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Test DG15 ===\n");
        
        // Generate DG15
        String dg15Path = "release/dg15.bin";
        DG15Builder.generateToFile(dg15Path);
        
        // Parse DG15 back
        DG15Info info = DG15Parser.parse(dg15Path);
        System.out.println("Parsed DG15: " + info);
        System.out.println();
        
        System.out.println("=== Test SOD ===\n");
        
        // Prepare DG file paths (assuming they exist)
        Map<Integer, String> dgFiles = new HashMap<>();
        dgFiles.put(0x0101, "release/dg1.bin");
        dgFiles.put(0x0102, "release/dg2.bin");
        dgFiles.put(0x010B, "release/dg11.bin");
        dgFiles.put(0x010C, "release/dg12.bin");
        dgFiles.put(0x010F, "release/dg15.bin");
        
        // Build SOD
        String sodPath = "release/sod.bin";
        SODBuilder.buildToFile(dgFiles, sodPath);
        
        // Parse SOD back
        SODInfo sodInfo = SODParser.parse(sodPath);
        System.out.println("Parsed SOD: " + sodInfo);
        
        System.out.println("\nDone!");
    }
}
