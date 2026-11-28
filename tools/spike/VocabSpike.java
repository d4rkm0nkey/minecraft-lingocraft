import org.vosk.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.Gson;

public class VocabSpike {
    public static void main(String[] a) throws Exception {
        String l = a[0], code = a[1], model = a[2];
        Map<?,?> lang = new Gson().fromJson(Files.readString(Path.of("lang/"+code+".json")), Map.class);
        Map<?,?> en = new Gson().fromJson(Files.readString(Path.of("lang/en_us.json")), Map.class);
        Set<String> words = new TreeSet<>(); List<String> names = new ArrayList<>();
        for (Object k : en.keySet()) { String key = (String) k;
            if (!key.matches("(item|block)\\.minecraft\\.[a-z0-9_]+")) continue;
            String n = ((String) lang.get(key)); if (n == null) continue; n = n.toLowerCase(Locale.ROOT);
            names.add(n); for (String w : n.split("[\\s\\-]+")) if (!w.isBlank()) words.add(w); }
        LibVosk.setLogLevel(LogLevel.WARNINGS);
        Model m = new Model("models/"+model);
        Recognizer r = new Recognizer(m, 16000, new Gson().toJson(new ArrayList<>(words)));
        r.close(); m.close();
        Files.writeString(Path.of("vocab-"+l+".names"), String.join("\n", names));
        Files.writeString(Path.of("vocab-"+l+".words"), String.join("\n", words));
    }
}
