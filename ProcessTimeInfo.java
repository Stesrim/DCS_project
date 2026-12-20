class ProcessTimeInfo {

    /**
     * process 剛產生的時間
     */
    private final double arrivalTime;

    /**
     * process 允許發出訊息想要進入 critical section 的時間
     */
    private double criticalSectionAdmissionTime;

    /**
     * @param arrivalTime 一個 process 剛產生的時間
     */
    public ProcessTimeInfo(double arrivalTime) {
        this.arrivalTime = arrivalTime;
        this.criticalSectionAdmissionTime = 0;
    }

    public double getArrivalTime() {return arrivalTime;}

    public double getCriticalSectionAdmissionTime() {return criticalSectionAdmissionTime;}

    public void setCriticalSectionAdmissionTime(double time) {criticalSectionAdmissionTime = time;}
}

