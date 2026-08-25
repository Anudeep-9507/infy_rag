import org.springframework.ai.document.Document;

public class CheckApi {
    public static void main(String[] args) {
        java.lang.reflect.Method[] methods = Document.class.getMethods();
        for (java.lang.reflect.Method m : methods) {
            System.out.println(m.getName());
        }
    }
}
