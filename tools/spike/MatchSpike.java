import org.vosk.*;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;
import com.google.gson.*;

public class MatchSpike {
    static final Map<String, String> MODEL = Map.of("en","vosk-model-small-en-us-0.15","de","vosk-model-small-de-0.15","fr","vosk-model-small-fr-0.22","es","vosk-model-small-es-0.42","it","vosk-model-small-it-0.22");
    static final Map<String, String> CODE = Map.of("en","en_us","de","de_de","fr","fr_fr","es","es_es","it","it_it");
    static final Map<String, Set<String>> ART = Map.of("en",Set.of("the","a","an"),"de",Set.of("den","die","das","der","einen","eine","ein"),"fr",Set.of("le","la","les","l","un","une","des"),"es",Set.of("el","la","los","las","un","una"),"it",Set.of("il","lo","la","i","gli","le","l","un","una","uno"));
    static final String[] INV = {"block.minecraft.stone","block.minecraft.dirt","block.minecraft.oak_planks","block.minecraft.torch","item.minecraft.bread","block.minecraft.crafting_table","item.minecraft.iron_sword","item.minecraft.coal","block.minecraft.sand","item.minecraft.stick"};

    static String norm(String s) { return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^a-z]", ""); }
    static int lev(String a, String b) { int[] p = new int[b.length()+1], c = new int[b.length()+1]; for (int j=0;j<=b.length();j++) p[j]=j;
        for (int i=1;i<=a.length();i++){ c[0]=i; for(int j=1;j<=b.length();j++) c[j]=Math.min(Math.min(c[j-1]+1,p[j]+1),p[j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1)); int[] t=p;p=c;c=t;} return p[b.length()]; }
    /** item part of the utterance: drop the first word (verb) and leading articles */
    static String itemPart(String l, String text) { List<String> w = new ArrayList<>(List.of(text.replace("'", " ").split("\\s+"))); if (!w.isEmpty()) w.remove(0); while (!w.isEmpty() && ART.get(l).contains(w.get(0))) w.remove(0); return String.join(" ", w); }
    static String best(String heard, Map<String,String> cands) { String h = norm(heard); String bk=null; double bs=9;
        for (var e : cands.entrySet()) { String n = norm(e.getValue()); double s = (double) lev(h, n) / Math.max(n.length(), 1); if (s < bs) { bs = s; bk = e.getKey(); } } return bk + String.format(" (%.2f)", bs); }

    public static void main(String[] a) throws Exception {
        LibVosk.setLogLevel(LogLevel.WARNINGS);
        List<String[]> rows = Files.readAllLines(Path.of("phrases.tsv")).stream().map(s -> s.split("\t")).toList();
        int ok10=0, okAll=0, i=0;
        for (String l : List.of("en","de","fr","es","it")) {
            Map<?,?> lang = new Gson().fromJson(Files.readString(Path.of("lang/"+CODE.get(l)+".json")), Map.class);
            Map<String,String> all = new LinkedHashMap<>();
            for (Object k : lang.keySet()) if (((String)k).matches("(item|block)\\.minecraft\\.[a-z0-9_]+")) all.put((String)k, (String) lang.get(k));
            Model model = new Model("models/"+MODEL.get(l));
            int n = 0;
            for (String[] r : rows) { n++; if (!r[0].equals(l)) continue; i++;
                Path wav = Path.of("tts2/"+l+"-"+String.format("%02d", n)+".wav");
                byte[] pcm; try (var in = javax.sound.sampled.AudioSystem.getAudioInputStream(wav.toFile())) { pcm = in.readAllBytes(); }
                Recognizer rec = new Recognizer(model, 16000); rec.acceptWaveForm(pcm, pcm.length);
                String text = JsonParser.parseString(rec.getFinalResult()).getAsJsonObject().get("text").getAsString(); rec.close();
                Map<String,String> inv = new LinkedHashMap<>(); for (String k : INV) inv.put(k, all.get(k)); inv.put(r[3], all.get(r[3]));
                String part = itemPart(l, text), b10 = best(part, inv), bAll = best(part, all);
                boolean o10 = b10.startsWith(r[3]+" "), oAll = bAll.startsWith(r[3]+" "); if (o10) ok10++; if (oAll) okAll++;
                System.out.printf("%s %-32s heard=%-34s inv11:%s  all:%s %s%n", l, r[2], "\""+text+"\"", o10?"OK":"FAIL", oAll?"OK":"FAIL "+bAll, "");
            }
            model.close();
        }
        System.out.printf("Treffer: Inventar (11 Kandidaten) %d/%d, alle Items (~1850) %d/%d%n", ok10, i, okAll, i);
    }
}
