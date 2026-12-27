import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import wayfarer.core.building.Blueprint;
import wayfarer.core.building.BuildRules;

/** Check the same blocks strings that go into Wayfarer's build tool. */
final class CheckBlueprint {
    public static void main(String[] args) throws Exception {
        int sections = 0, total = 0;
        try (var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String header;
            while ((header = in.readLine()) != null) {
                int expected = Integer.parseInt(header);
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null && !line.isEmpty()) body.append(line).append('\n');
                var result = Blueprint.read(body.toString());
                sections++;
                if (result.refusal() != null) throw new IllegalArgumentException(sections + " " + result.refusal().text());
                int actual = result.design().blocks().size();
                if (actual != expected || actual > BuildRules.MAX_LEFT) {
                    throw new IllegalArgumentException(sections + " counted " + actual + ", expected " + expected);
                }
                total += actual;
            }
        }
        System.out.println("Blueprint.read accepted " + sections + " sections, " + total + " placements");
    }
}
