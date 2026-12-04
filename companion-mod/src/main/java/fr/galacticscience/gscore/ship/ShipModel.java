package fr.galacticscience.gscore.ship;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.galacticscience.gscore.GsCore;

/**
 * The Meridian as a list of simple volumes, read from {@code assets/gscore/ship/meridienne.json} (written by {@code tools/ship/models.py}).
 * One description serves two readers: the client draws the volumes as textured faces (the ship that falls in the intro, the emergency
 * module it drops, the parachutes), and the wreck builder asks each volume whether a point lies inside it, so that the wreck on the
 * ground is the very same object as the ship in the sky. No Minecraft class is used here: it loads on both sides.
 *
 * <p>Frame of the model: +Z towards the nose, +Y up, 1 unit = 1 block; the stern of the fuselage is at z = 0, the engines go to about
 * z = -4.6 and the antenna to 67. Three kinds of volume: {@code lathe} (a solid of revolution around Z with a regular polygon of
 * {@code n} sides, 8 = octagon with flat sides on the axes), {@code box} and {@code ext} (a convex polygon extruded in the xz or yz plane).
 * Common fields: {@code m} material, {@code mir} (also a copy mirrored on X), {@code rep} (angles in degrees, repeated around Z), {@code grp}
 * ("hull": a volume of the hollow fuselage, the others are solid).
 */
public final class ShipModel {
    private static final String FILE = "/assets/" + GsCore.MOD_ID + "/ship/meridienne.json";
    /** Where the middle of the ship is on Z: the cinematic puts this point on the flight path. */
    public static final double CENTER_Z = 31.2;
    /** Z of the break: the fuselage splits in two here when the ship hits the ground. */
    public static final double CUT_Z = 24.0;
    /** First and last Z of the ship (engines, antenna tip). */
    public static final double MIN_Z = -4.7;
    public static final double MAX_Z = 67.2;

    public enum Kind {
        LATHE, BOX, EXT
    }

    /** One volume. Fields that do not belong to its kind are empty. */
    public static final class Solid {
        public final Kind kind;
        public final String material;
        public final String group;
        final double[][] profile;
        final int sides;
        final double scaleX;
        final double scaleY;
        final double centerX;
        final double centerY;
        final boolean cap0;
        final boolean cap1;
        final double[] center;
        final double[] size;
        final double[] rotation;
        final boolean planeXz;
        final double[][] polygon;
        final double a0;
        final double a1;
        final boolean mirror;
        final double[] repeat;
        private final double[] cos;
        private final double[] sin;

        private Solid(JsonObject o) {
            this.kind = switch (o.get("t").getAsString()) {
                case "lathe" -> Kind.LATHE;
                case "box" -> Kind.BOX;
                default -> Kind.EXT;
            };
            this.material = o.get("m").getAsString();
            this.group = o.has("grp") ? o.get("grp").getAsString() : "";
            this.mirror = o.has("mir") && o.get("mir").getAsInt() != 0;
            this.repeat = o.has("rep") ? numbers(o.getAsJsonArray("rep")) : new double[] {0.0};
            if (kind == Kind.LATHE) {
                JsonArray p = o.getAsJsonArray("p");
                this.profile = new double[p.size()][];
                for (int i = 0; i < p.size(); i++) {
                    this.profile[i] = numbers(p.get(i).getAsJsonArray());
                }
                this.sides = o.get("n").getAsInt();
                this.scaleX = o.has("sx") ? o.get("sx").getAsDouble() : 1.0;
                this.scaleY = o.has("sy") ? o.get("sy").getAsDouble() : 1.0;
                double[] c = o.has("c") ? numbers(o.getAsJsonArray("c")) : new double[] {0.0, 0.0};
                this.centerX = c[0];
                this.centerY = c[1];
                double[] caps = o.has("caps") ? numbers(o.getAsJsonArray("caps")) : new double[] {0, 0};
                this.cap0 = caps[0] != 0;
                this.cap1 = caps[1] != 0;
                this.cos = new double[sides];
                this.sin = new double[sides];
                for (int m = 0; m < sides; m++) {
                    cos[m] = Math.cos(Math.PI * 2 * m / sides);
                    sin[m] = Math.sin(Math.PI * 2 * m / sides);
                }
            } else {
                this.profile = null;
                this.sides = 0;
                this.scaleX = 1.0;
                this.scaleY = 1.0;
                this.centerX = 0.0;
                this.centerY = 0.0;
                this.cap0 = false;
                this.cap1 = false;
                this.cos = null;
                this.sin = null;
            }
            if (kind == Kind.BOX) {
                this.center = numbers(o.getAsJsonArray("c"));
                this.size = numbers(o.getAsJsonArray("s"));
                this.rotation = o.has("rot") ? numbers(o.getAsJsonArray("rot")) : new double[] {0, 0, 0};
            } else {
                this.center = null;
                this.size = null;
                this.rotation = null;
            }
            if (kind == Kind.EXT) {
                this.planeXz = o.get("plane").getAsString().equals("xz");
                JsonArray pts = o.getAsJsonArray("pts");
                this.polygon = new double[pts.size()][];
                for (int i = 0; i < pts.size(); i++) {
                    this.polygon[i] = numbers(pts.get(i).getAsJsonArray());
                }
                this.a0 = o.get("a0").getAsDouble();
                this.a1 = o.get("a1").getAsDouble();
            } else {
                this.planeXz = false;
                this.polygon = null;
                this.a0 = 0.0;
                this.a1 = 0.0;
            }
        }
    }

    /** One face of the drawn model: 4 corners (a triangle repeats its last one), texture coordinates in blocks, outward normal. */
    public record Quad(String material, float[] pos, float[] uv, float[] normal) {
    }

    public final List<Solid> ship = new ArrayList<>();
    public final List<Solid> pod = new ArrayList<>();
    public final List<Solid> chute = new ArrayList<>();
    /** Where the module sits under the belly (model frame of the ship). */
    public final double[] podMount;
    /** Nozzles: x, y, z of the exit and radius. */
    public final List<double[]> engines = new ArrayList<>();

    private static ShipModel instance;

    private ShipModel(JsonObject root) {
        for (JsonElement e : root.getAsJsonArray("solids")) {
            JsonObject o = e.getAsJsonObject();
            if (!o.has("only") || !o.get("only").getAsString().equals("broken")) {
                ship.add(new Solid(o));
            }
        }
        JsonObject podObject = root.getAsJsonObject("pod");
        this.podMount = numbers(podObject.getAsJsonArray("mount"));
        for (JsonElement e : podObject.getAsJsonArray("solids")) {
            pod.add(new Solid(e.getAsJsonObject()));
        }
        for (JsonElement e : root.getAsJsonObject("chute").getAsJsonArray("solids")) {
            chute.add(new Solid(e.getAsJsonObject()));
        }
        for (JsonElement e : root.getAsJsonArray("engines")) {
            engines.add(numbers(e.getAsJsonArray()));
        }
    }

    /** The model of the Meridian (read once). */
    public static synchronized ShipModel get() {
        if (instance == null) {
            try (InputStream stream = ShipModel.class.getResourceAsStream(FILE)) {
                if (stream == null) {
                    throw new IllegalStateException("Missing resource " + FILE);
                }
                instance = new ShipModel(JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + FILE, e);
            }
        }
        return instance;
    }

    private static double[] numbers(JsonArray array) {
        double[] out = new double[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsDouble();
        }
        return out;
    }

    // ------------------------------------------------------------------ is a point inside (the wreck)

    /**
     * True when the point lies inside the ship's hollow fuselage taken as a solid (the envelope the wreck hollows out). The model is
     * not cut at the break: the two pieces of the wreck both use it whole.
     */
    public boolean inHull(double x, double y, double z) {
        for (Solid s : ship) {
            if (!s.group.isEmpty() && contains(s, x, y, z)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The material of the last volume of the ship that holds the point (later volumes are the details drawn over the first ones), or
     * null. Thin volumes count as at least one block thick, so that antennas and portholes do not fall between the cells of a grid.
     */
    @Nullable
    public String materialAt(double x, double y, double z) {
        String found = null;
        for (Solid s : ship) {
            if (contains(s, x, y, z)) {
                found = s.material;
            }
        }
        return found;
    }

    /** Point in volume, in the frame of the model, repeats and mirrors included. */
    public boolean contains(Solid s, double x, double y, double z) {
        for (double angle : s.repeat) {
            double px = x;
            double py = y;
            if (angle != 0.0) {
                double c = Math.cos(Math.toRadians(-angle));
                double sn = Math.sin(Math.toRadians(-angle));
                px = x * c - y * sn;
                py = x * sn + y * c;
            }
            if (inside(s, px, py, z) || s.mirror && inside(s, -px, py, z)) {
                return true;
            }
        }
        return false;
    }

    private static boolean inside(Solid s, double x, double y, double z) {
        return switch (s.kind) {
            case LATHE -> insideLathe(s, x, y, z);
            case BOX -> insideBox(s, x, y, z);
            case EXT -> insideExt(s, x, y, z);
        };
    }

    private static boolean insideLathe(Solid s, double x, double y, double z) {
        double[][] p = s.profile;
        double radius = -1;
        for (int i = 0; i + 1 < p.length; i++) {
            double z0 = p[i][0];
            double z1 = p[i + 1][0];
            if (z1 == z0) {
                continue;
            }
            if (z >= Math.min(z0, z1) && z <= Math.max(z0, z1)) {
                radius = p[i][1] + (p[i + 1][1] - p[i][1]) * (z - z0) / (z1 - z0);
                break;
            }
        }
        if (radius < 0) {
            return false;
        }
        if (s.sides <= 4) {
            radius = Math.max(radius, 0.8);
        }
        double apothem = radius * Math.cos(Math.PI / s.sides);
        double u = (x - s.centerX) / s.scaleX;
        double v = (y - s.centerY) / s.scaleY;
        for (int m = 0; m < s.sides; m++) {
            if (u * s.cos[m] + v * s.sin[m] > apothem) {
                return false;
            }
        }
        return true;
    }

    private static boolean insideBox(Solid s, double x, double y, double z) {
        double dx = x - s.center[0];
        double dy = y - s.center[1];
        double dz = z - s.center[2];
        double[] r = s.rotation;
        if (r[2] != 0) {
            double c = Math.cos(Math.toRadians(-r[2]));
            double sn = Math.sin(Math.toRadians(-r[2]));
            double nx = dx * c - dy * sn;
            dy = dx * sn + dy * c;
            dx = nx;
        }
        if (r[1] != 0) {
            double c = Math.cos(Math.toRadians(-r[1]));
            double sn = Math.sin(Math.toRadians(-r[1]));
            double nx = dx * c + dz * sn;
            dz = -dx * sn + dz * c;
            dx = nx;
        }
        if (r[0] != 0) {
            double c = Math.cos(Math.toRadians(-r[0]));
            double sn = Math.sin(Math.toRadians(-r[0]));
            double ny = dy * c - dz * sn;
            dz = dy * sn + dz * c;
            dy = ny;
        }
        boolean glass = s.material.equals("glass");
        return Math.abs(dx) <= half(s.size[0], glass) && Math.abs(dy) <= half(s.size[1], glass) && Math.abs(dz) <= half(s.size[2], glass);
    }

    /** Half size of a box side for the grid: at least half a block, and a thin pane of glass reaches through the whole skin. */
    private static double half(double size, boolean glass) {
        if (glass && size < 0.5) {
            return 1.3;
        }
        return Math.max(size / 2, 0.5);
    }

    private static boolean insideExt(Solid s, double x, double y, double z) {
        double a = s.planeXz ? y : x;
        double u = s.planeXz ? x : y;
        double half = Math.max((s.a1 - s.a0) / 2, 0.8);
        if (Math.abs(a - (s.a0 + s.a1) / 2) > half) {
            return false;
        }
        double[][] pts = s.polygon;
        boolean positive = false;
        boolean negative = false;
        for (int i = 0; i < pts.length; i++) {
            double[] p = pts[i];
            double[] q = pts[(i + 1) % pts.length];
            double cross = (q[0] - p[0]) * (z - p[1]) - (q[1] - p[1]) * (u - p[0]);
            if (cross > 0) {
                positive = true;
            } else if (cross < 0) {
                negative = true;
            }
            if (positive && negative) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ faces (the client)

    /** All the faces of a list of volumes, repeats and mirrors applied. Texture coordinates are in blocks. */
    public static List<Quad> quads(List<Solid> solids) {
        List<Quad> out = new ArrayList<>();
        for (Solid s : solids) {
            List<double[][]> base = new ArrayList<>();
            List<double[][]> baseUv = new ArrayList<>();
            List<double[]> baseNormal = new ArrayList<>();
            switch (s.kind) {
                case LATHE -> latheFaces(s, base, baseUv, baseNormal);
                case BOX -> boxFaces(s, base, baseUv, baseNormal);
                case EXT -> extFaces(s, base, baseUv, baseNormal);
            }
            for (double angle : s.repeat) {
                for (int mirror = 0; mirror < (s.mirror ? 2 : 1); mirror++) {
                    instance(s, base, baseUv, baseNormal, angle, mirror == 1, out);
                }
            }
        }
        return out;
    }

    private static void instance(Solid s, List<double[][]> faces, List<double[][]> uvs, List<double[]> normals, double angle,
            boolean mirror, List<Quad> out) {
        List<double[][]> placed = new ArrayList<>();
        double[] centroid = new double[3];
        int count = 0;
        for (double[][] face : faces) {
            double[][] moved = new double[face.length][];
            for (int i = 0; i < face.length; i++) {
                moved[i] = transform(face[i], angle, mirror);
                for (int k = 0; k < 3; k++) {
                    centroid[k] += moved[i][k];
                }
                count++;
            }
            placed.add(moved);
        }
        for (int k = 0; k < 3; k++) {
            centroid[k] /= Math.max(count, 1);
        }
        for (int f = 0; f < placed.size(); f++) {
            double[][] v = placed.get(f);
            double[] n = normals.get(f);
            if (n != null) {
                n = transform(n, angle, mirror);
            } else {
                n = cross(sub(v[1], v[0]), sub(v[2], v[0]));
                if (length(n) < 1.0E-9 && v.length > 3) {
                    n = cross(sub(v[2], v[0]), sub(v[3], v[0]));
                }
                if (length(n) < 1.0E-9) {
                    continue;
                }
                double[] mid = new double[3];
                for (double[] p : v) {
                    for (int k = 0; k < 3; k++) {
                        mid[k] += p[k] / v.length;
                    }
                }
                double[] outward = sub(mid, centroid);
                if (n[0] * outward[0] + n[1] * outward[1] + n[2] * outward[2] < 0) {
                    n = new double[] {-n[0], -n[1], -n[2]};
                }
            }
            double len = length(n);
            float[] pos = new float[12];
            float[] uv = new float[8];
            double[][] uvf = uvs.get(f);
            for (int i = 0; i < 4; i++) {
                double[] p = v[Math.min(i, v.length - 1)];
                double[] t = uvf[Math.min(i, uvf.length - 1)];
                pos[i * 3] = (float) p[0];
                pos[i * 3 + 1] = (float) p[1];
                pos[i * 3 + 2] = (float) p[2];
                uv[i * 2] = (float) t[0];
                uv[i * 2 + 1] = (float) t[1];
            }
            out.add(new Quad(s.material, pos, uv, new float[] {(float) (n[0] / len), (float) (n[1] / len), (float) (n[2] / len)}));
        }
    }

    /** Mirror on X first, then the turn around Z (the order the tools use). */
    private static double[] transform(double[] p, double angle, boolean mirror) {
        double x = mirror ? -p[0] : p[0];
        double y = p[1];
        if (angle != 0.0) {
            double c = Math.cos(Math.toRadians(angle));
            double sn = Math.sin(Math.toRadians(angle));
            double nx = x * c - y * sn;
            y = x * sn + y * c;
            x = nx;
        }
        return new double[] {x, y, p[2]};
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double length(double[] a) {
        return Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    private static double[][] ring(Solid s, double z, double r) {
        double[][] pts = new double[s.sides][];
        for (int k = 0; k < s.sides; k++) {
            double a = Math.PI * 2 * k / s.sides + Math.PI / s.sides;
            pts[k] = new double[] {s.centerX + s.scaleX * r * Math.cos(a), s.centerY + s.scaleY * r * Math.sin(a), z};
        }
        return pts;
    }

    private static void latheFaces(Solid s, List<double[][]> faces, List<double[][]> uvs, List<double[]> normals) {
        double[][] p = s.profile;
        for (int i = 0; i + 1 < p.length; i++) {
            double z0 = p[i][0];
            double r0 = p[i][1];
            double z1 = p[i + 1][0];
            double r1 = p[i + 1][1];
            if (Math.abs(z1 - z0) < 1.0E-6 && Math.abs(r1 - r0) < 1.0E-6) {
                continue;
            }
            double[][] a = ring(s, z0, r0);
            double[][] b = ring(s, z1, r1);
            double w = 2 * ((r0 + r1) / 2) * Math.sin(Math.PI / s.sides);
            for (int k = 0; k < s.sides; k++) {
                int k1 = (k + 1) % s.sides;
                faces.add(new double[][] {a[k], a[k1], b[k1], b[k]});
                uvs.add(new double[][] {{k * w, z0}, {(k + 1) * w, z0}, {(k + 1) * w, z1}, {k * w, z1}});
                normals.add(null);
            }
        }
        if (s.cap0) {
            cap(s, p[0][0], p[0][1], -1, faces, uvs, normals);
        }
        if (s.cap1) {
            cap(s, p[p.length - 1][0], p[p.length - 1][1], 1, faces, uvs, normals);
        }
    }

    private static void cap(Solid s, double z, double r, double nz, List<double[][]> faces, List<double[][]> uvs, List<double[]> normals) {
        double[][] ring = ring(s, z, r);
        double[] c = {s.centerX, s.centerY, z};
        for (int k = 0; k < s.sides; k++) {
            int k1 = (k + 1) % s.sides;
            faces.add(new double[][] {c, ring[k], ring[k1]});
            uvs.add(new double[][] {{c[0], c[1]}, {ring[k][0], ring[k][1]}, {ring[k1][0], ring[k1][1]}});
            normals.add(new double[] {0, 0, nz});
        }
    }

    private static final int[][][] BOX_CORNERS = {
            {{1, -1, -1}, {1, 1, -1}, {1, 1, 1}, {1, -1, 1}},
            {{-1, -1, 1}, {-1, 1, 1}, {-1, 1, -1}, {-1, -1, -1}},
            {{-1, 1, -1}, {-1, 1, 1}, {1, 1, 1}, {1, 1, -1}},
            {{-1, -1, 1}, {-1, -1, -1}, {1, -1, -1}, {1, -1, 1}},
            {{-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}},
            {{1, -1, -1}, {-1, -1, -1}, {-1, 1, -1}, {1, 1, -1}}};
    /** Which two coordinates give the texture of each face: 0 = (z, y), 1 = (x, z), 2 = (x, y). */
    private static final int[] BOX_UV = {0, 0, 1, 1, 2, 2};

    private static void boxFaces(Solid s, List<double[][]> faces, List<double[][]> uvs, List<double[]> normals) {
        double hx = s.size[0] / 2;
        double hy = s.size[1] / 2;
        double hz = s.size[2] / 2;
        for (int f = 0; f < 6; f++) {
            double[][] v = new double[4][];
            double[][] t = new double[4][];
            for (int i = 0; i < 4; i++) {
                int[] q = BOX_CORNERS[f][i];
                double[] local = {q[0] * hx, q[1] * hy, q[2] * hz};
                double[] world = boxRotate(s, local);
                v[i] = world;
                double[] at = {local[0] + s.center[0], local[1] + s.center[1], local[2] + s.center[2]};
                t[i] = switch (BOX_UV[f]) {
                    case 0 -> new double[] {at[2], at[1]};
                    case 1 -> new double[] {at[0], at[2]};
                    default -> new double[] {at[0], at[1]};
                };
            }
            faces.add(v);
            uvs.add(t);
            normals.add(null);
        }
    }

    /** The turn of a box: around Z, then Y, then X, then moved to its centre. */
    private static double[] boxRotate(Solid s, double[] p) {
        double x = p[0];
        double y = p[1];
        double z = p[2];
        double[] r = s.rotation;
        if (r[2] != 0) {
            double c = Math.cos(Math.toRadians(r[2]));
            double sn = Math.sin(Math.toRadians(r[2]));
            double nx = x * c - y * sn;
            y = x * sn + y * c;
            x = nx;
        }
        if (r[1] != 0) {
            double c = Math.cos(Math.toRadians(r[1]));
            double sn = Math.sin(Math.toRadians(r[1]));
            double nx = x * c + z * sn;
            z = -x * sn + z * c;
            x = nx;
        }
        if (r[0] != 0) {
            double c = Math.cos(Math.toRadians(r[0]));
            double sn = Math.sin(Math.toRadians(r[0]));
            double ny = y * c - z * sn;
            z = y * sn + z * c;
            y = ny;
        }
        return new double[] {x + s.center[0], y + s.center[1], z + s.center[2]};
    }

    private static double[] extVertex(Solid s, double[] p, double a) {
        return s.planeXz ? new double[] {p[0], a, p[1]} : new double[] {a, p[0], p[1]};
    }

    private static void extFaces(Solid s, List<double[][]> faces, List<double[][]> uvs, List<double[]> normals) {
        double[][] pts = s.polygon;
        int m = pts.length;
        for (double a : new double[] {s.a0, s.a1}) {
            for (int i = 1; i < m - 1; i++) {
                faces.add(new double[][] {extVertex(s, pts[0], a), extVertex(s, pts[i], a), extVertex(s, pts[i + 1], a)});
                uvs.add(new double[][] {pts[0], pts[i], pts[i + 1]});
                normals.add(null);
            }
        }
        double run = 0;
        for (int i = 0; i < m; i++) {
            double[] p = pts[i];
            double[] q = pts[(i + 1) % m];
            double len = Math.hypot(q[0] - p[0], q[1] - p[1]);
            faces.add(new double[][] {extVertex(s, p, s.a0), extVertex(s, q, s.a0), extVertex(s, q, s.a1), extVertex(s, p, s.a1)});
            uvs.add(new double[][] {{run, s.a0}, {run + len, s.a0}, {run + len, s.a1}, {run, s.a1}});
            normals.add(null);
            run += len;
        }
    }
}
