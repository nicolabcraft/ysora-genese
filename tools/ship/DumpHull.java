import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import fr.galacticscience.gscore.ship.ShipModel;

/**
 * Maquettes de l'interieur : voxelise un troncon DROIT de la Meridienne comme WreckBuilder.buildModelSection (meme ShipModel, memes
 * regles : enveloppe, interieur = enveloppe entouree d'enveloppe, plancher sous -3,6 de l'axe, peau d'une epaisseur), sans le monde ni
 * la rotation. Ecrit une cellule par ligne : x(= cote rs) y(= hauteur sur l'axe) z(= t depuis le troncon) type materiau.
 * type : I interieur (air), F plancher, S peau, O solide hors coque (ailerons, tuyeres, antenne).
 *
 * Usage : javac -cp gson.jar;<stub> ... puis java DumpHull front|rear <fichier de sortie>
 */
public class DumpHull {
    static final double CUT_Z = ShipModel.CUT_Z, MIN_Z = ShipModel.MIN_Z, MAX_Z = ShipModel.MAX_Z;
    static final double FLOOR_DEPTH = 3.6;

    public static void main(String[] args) throws IOException {
        boolean front = args[0].equals("front");
        double length = front ? MAX_Z - CUT_Z : CUT_Z - MIN_Z;
        double z0 = front ? CUT_Z : MIN_Z;
        double extent = front ? 12.0 : 18.0;
        ShipModel model = ShipModel.get();
        int hx = (int) Math.ceil(extent + 2);
        int nx = 2 * hx + 1, ny = 2 * hx + 1, nz = (int) Math.ceil(length) + 2;
        // grille : cx = -hx..hx (x = cote), cy = -hx..hx, cz = -1..nz-2
        boolean[] env = new boolean[nx * ny * nz];
        for (int ix = 0; ix < nx; ix++) for (int iy = 0; iy < ny; iy++) for (int iz = 0; iz < nz; iz++) {
            double rs = ix - hx + 0.5, ru = iy - hx + 0.5, t = iz - 1 + 0.5;
            env[(ix * ny + iy) * nz + iz] = model.inHull(-rs, ru, z0 + t);
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(Path.of(args[1]), StandardCharsets.UTF_8))) {
            w.println("# " + args[0] + " length " + length);
            for (int ix = 0; ix < nx; ix++) for (int iy = 0; iy < ny; iy++) for (int iz = 0; iz < nz; iz++) {
                double rs = ix - hx + 0.5, ru = iy - hx + 0.5, t = iz - 1 + 0.5;
                if (t < 0 || t >= length) continue;
                String material = model.materialAt(-rs, ru, z0 + t);
                int x = ix - hx, y = iy - hx, z = iz - 1;
                if (env[(ix * ny + iy) * nz + iz]) {
                    boolean in = ix >= 1 && iy >= 1 && iz >= 1 && ix <= nx - 2 && iy <= ny - 2 && iz <= nz - 2
                            && env[((ix - 1) * ny + iy) * nz + iz] && env[((ix + 1) * ny + iy) * nz + iz]
                            && env[(ix * ny + iy - 1) * nz + iz] && env[(ix * ny + iy + 1) * nz + iz]
                            && env[(ix * ny + iy) * nz + iz - 1] && env[(ix * ny + iy) * nz + iz + 1];
                    if (in) {
                        w.println(x + " " + y + " " + z + " " + (ru >= -FLOOR_DEPTH ? "I" : "F") + " -");
                    } else {
                        w.println(x + " " + y + " " + z + " S " + (material != null ? material : "white"));
                    }
                } else if (material != null) {
                    w.println(x + " " + y + " " + z + " O " + material);
                }
            }
        }
    }
}
