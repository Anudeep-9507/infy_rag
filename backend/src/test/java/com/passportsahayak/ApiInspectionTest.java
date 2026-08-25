package com.passportsahayak;

import org.junit.jupiter.api.Test;
import java.lang.reflect.Method;

public class ApiInspectionTest {
    @Test
    public void inspectDocumentBuilderApi() {
        System.out.println("=== Document.Builder API Methods ===");
        try {
            Class<?> builderClass = Class.forName("org.springframework.ai.document.Document$Builder");
            for (Method m : builderClass.getMethods()) {
                System.out.println("Builder Method: " + m.getName());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
