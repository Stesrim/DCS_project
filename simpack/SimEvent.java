package simpack;

public class SimEvent {
    public int id;
    public double time;
    public TOKEN token;
    public int priority;

    public SimEvent() {
        token = new TOKEN();
    }
}