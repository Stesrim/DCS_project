import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        // 1 = line, 2 = star, 3 = R-star
        int[] cases = {1, 2, 3};
        double[] rates = {0.01, 0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1};

        // System.out.println("================ START RICART ================");
        // for (int c : cases) {
        //     for (double rate : rates) {
        //         String fakeInput = rate + "\n" + c + "\n";
        //         System.setIn(new ByteArrayInputStream(fakeInput.getBytes(StandardCharsets.UTF_8)));

        //         DistributedMutualExclusion ricart = new Ricart();
        //         DistributedMutualExclusion.Total_message = 0;
        //         ricart.run();
        //     }
        // }

        System.out.println("\n================ START RAYMOND ================");
        for (int c : cases) {
            for (double rate : rates) {
                String fakeInput = rate + "\n" + c + "\n";
                System.setIn(new ByteArrayInputStream(fakeInput.getBytes(StandardCharsets.UTF_8)));

                DistributedMutualExclusion raymond = new Raymond();
                DistributedMutualExclusion.Total_message = 0;
                raymond.run();
            }
        }
    }
}