package nyx.nyxframe;

import nyx.nyxframe.core.Discard.DiscardServer;

public class Main {

    static void coreOrquester() throws Exception {
        int port = 25565;

        new DiscardServer(port).run();
    }

    static void main() throws Exception {
        coreOrquester();
    }

}