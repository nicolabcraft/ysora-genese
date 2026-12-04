import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import fr.galacticscience.gscore.ship.ShipModel;

/**
 * Controle du rendu sans lancer le jeu : ecrit les faces que le client dessinerait (ShipModel.quads, le meme code), une face par
 * ligne : materiau, 12 coordonnees, 8 de texture, 3 de normale. Lu par render_check.py.
 *
 * Usage (apres ./gradlew compileJava) :
 *   javac -cp companion-mod/build/classes/java/main;gson.jar -d <tmp> tools/ship/DumpQuads.java
 *   java -cp <tmp>;companion-mod/build/classes/java/main;companion-mod/src/main/resources;gson.jar DumpQuads <dossier de sortie>
 */
public class DumpQuads {
    public static void main(String[] args) throws IOException {
        Path out = Path.of(args[0]);
        Files.createDirectories(out);
        ShipModel m = ShipModel.get();
        double[] mount = m.podMount;
        // le vaisseau, avec le module dans son berceau : repere du module vers repere du vaisseau = mount + (x, -z, y)
        List<String> ship = new ArrayList<>();
        for (ShipModel.Quad q : ShipModel.quads(m.ship)) {
            ship.add(line(q, 0, 0, 0, 0));
        }
        for (ShipModel.Quad q : ShipModel.quads(m.pod)) {
            ship.add(line(q, 1, mount[0], mount[1], mount[2]));
        }
        Files.write(out.resolve("ship.tsv"), ship, StandardCharsets.UTF_8);
        // le module debout sous ses trois parachutes : repere du module vers le monde = (x, z, -y)
        List<String> pod = new ArrayList<>();
        for (ShipModel.Quad q : ShipModel.quads(m.pod)) {
            pod.add(line(q, 2, 0, 0, 0));
        }
        double spread = 6.0;
        double height = 14.0;
        for (int i = 0; i < 3; i++) {
            double angle = Math.toRadians(120.0 * i + 20.0);
            for (ShipModel.Quad q : ShipModel.quads(m.chute)) {
                pod.add(line(q, 3, Math.cos(angle) * spread, height, Math.sin(angle) * spread));
            }
        }
        Files.write(out.resolve("pod.tsv"), pod, StandardCharsets.UTF_8);
    }

    /** mode 0 : tel quel ; 1 : module sous le ventre ; 2 : module debout ; 3 : voile debout, deplacee. */
    private static String line(ShipModel.Quad q, int mode, double ox, double oy, double oz) {
        StringBuilder sb = new StringBuilder(q.material());
        float[] p = q.pos();
        float[] n = q.normal();
        double[] nn = tr(mode, n[0], n[1], n[2], 0, 0, 0);
        for (int i = 0; i < 4; i++) {
            double[] v = tr(mode, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], ox, oy, oz);
            sb.append('\t').append(v[0]).append('\t').append(v[1]).append('\t').append(v[2]);
        }
        for (float t : q.uv()) {
            sb.append('\t').append(t);
        }
        sb.append('\t').append(nn[0]).append('\t').append(nn[1]).append('\t').append(nn[2]);
        return sb.toString();
    }

    private static double[] tr(int mode, double x, double y, double z, double ox, double oy, double oz) {
        return switch (mode) {
            case 1 -> new double[] {ox + x, oy - z, oz + y};
            case 2 -> new double[] {x, z, -y};
            case 3 -> new double[] {ox + x, oy + z, oz - y};
            default -> new double[] {x, y, z};
        };
    }
}
