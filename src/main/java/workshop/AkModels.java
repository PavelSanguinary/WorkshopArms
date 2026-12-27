package workshop;

import java.util.Set;

/** Visual keys only. Keep the original nine anchors and scale the front post with the barrel. */
final class AkModels {
    static String[] layers(Kit k) {
        int finish = k.furniture() == 0 ? k.paint() : 3 + k.furniture();
        return new String[]{
            "frame3_" + k.paint(),
            "ak/stock" + finish + k.s(),
            k.feed() < 4 ? "ak/mag" + k.feed() : k.key(1),
            "ak/barrel" + k.b() + k.tip(),
            "ak/sight" + k.sight(),
            "ak/grip" + k.grip(),
            "ak/rail" + finish + k.rail(),
            k.decor() == 0 ? "" : "ak/aux" + k.decor(),
            k.furniture() == 0 ? "" : "ak/handle" + k.furniture(),
            k.sight() == 0 ? "ak/post" + k.b() : ""
        };
    }

    static void register(Set<String> names) {
        for (int finish=0; finish<7; finish++) {
            for (int i=0; i<2; i++) names.add("ak/stock" + finish + i);
            for (int i=0; i<3; i++) names.add("ak/rail" + finish + i);
        }
        for (int i=0; i<3; i++) {
            for (int t=0; t<3; t++) names.add("ak/barrel" + i + t);
            names.add("ak/post" + i);
            names.add("ak/grip" + i);
            names.add("ak/aux" + (i+1));
            names.add("ak/handle" + (i+1));
        }
        for (int i=0; i<4; i++) {
            names.add("ak/mag" + i);
            names.add("ak/sight" + i);
        }
    }
}
