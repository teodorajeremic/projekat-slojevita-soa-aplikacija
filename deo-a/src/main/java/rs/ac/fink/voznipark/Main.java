package rs.ac.fink.voznipark;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.grizzly.http.server.NetworkListener;
import org.glassfish.grizzly.threadpool.ThreadPoolConfig;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import rs.ac.fink.voznipark.config.Config;
import rs.ac.fink.voznipark.db.ResourcesManager;

import java.net.URI;

public class Main {

    public static void main(String[] args) throws Exception {
        // proveravamo konekciju sa bazom
        ResourcesManager.checkConnection();

        int port = Integer.parseInt(Config.get("server.port"));
        URI baseUri = URI.create("http://localhost:" + port + "/");

        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(baseUri, new AppConfig(), false);

        // dovoljno radnih niti da 50+ istovremenih zahteva zaista stigne do servisa u isto vreme
        // Sa podrazumevanim malim brojem niti zahtevi bi cekali u redu i test konkurentnosti ne bi pokazao gresku u verziji bez zastite
        for (NetworkListener listener : server.getListeners()) {
            listener.getTransport().setWorkerThreadPoolConfig(
                    ThreadPoolConfig.defaultConfig()
                            .setPoolName("vozni-park-worker")
                            .setCorePoolSize(64)
                            .setMaxPoolSize(64));
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdownNow();
            ResourcesManager.close();
        }));

        server.start();
        System.out.println("Vozni park (Deo A) radi na " + baseUri + "api/vozila");
        System.out.println("Zaustavljanje: Stop u IDE-u ili Ctrl+C");
        Thread.currentThread().join();
    }
}
