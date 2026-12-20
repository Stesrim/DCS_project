import simpack.Const;
import simpack.Sim;
import simpack.SimEvent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public abstract class DistributedMutualExclusion {

    /**
     * state constant，用來表示 模擬系統 產生一個新的 process
     */
    static final int PROCESS_ARRIVAL = 1;

    /**
     * state constant，用來表示某個 node 收到一個 request
     */
    static final int REQUEST_RECEIVED = 2;

    /**
     * state constant，用來表示 nodeNumbers 收到其他 nodes 傳回的 reply
     */
    static final int REPLY_RECEIVED = 3;

    /**
     * state constant，用來表示 process 進入 critical section
     */
    static final int EXECUTE_CS = 4;

    /**
     * 產生 process 的頻率
     */
    double arrival_rate;

    /**
     * process 佔用 critical section 所需的時間
     */
    double CSTime = 0.01;

    /**
     * 從一個 nodeNumbers 傳送一個 message 到 另一個 nodeNumbers 所需要的時間
     */
    double Trans_Time = 0.1;

    /**
     * simulation 時的 node 的總數
     */
    int nodeNumbers = 21;

    /**
     * 需要執行的 processes 的總數
     */
    private int num_left = 5000;

    /**
     * 模擬 最多允許多少個 node 數量
     */
    static final int MAX_NODE = 25;

    /**
     * process 從產生到成功進入 critical section 的等待時間 (R1) 統計資訊
     */
    final Statistics response_R1 = new Statistics();

    /**
     * process 從提出進入 critical section 的 request 到實際進入 critical section 的等待時間 (R2) 統計資訊
     */
    final Statistics response_R2 = new Statistics();

    /**
     * 記錄 critical section 被前一個 process 進入的時間與目前 process 進入的時間的差的統計資訊
     */
    final Statistics delay_time_D = new Statistics();

    /** todo
     * 紀錄 產生新的 process 所延遲的時間
     */
    final Statistics ran_var_stat = new Statistics();

    /**
     * 紀錄整個模擬過程中，所有節點累積傳送的訊息總數。
     */
    static double Total_message = 0;

    /**
     * 暫存 某node在一次進入 Critical Section 的過程中，所需的訊息交換數量（Request + Reply）。
     * 當節點完成 CS 後，會將 message_temp 加入 Total_message，並歸零。
     */
    static double message_temp = 0;


    /**
     * 記錄進入過 critical section 的 processes 的個數
     */
    private int departures;

    /**
     * 選擇你想要哪種case(1=line, 2=star, 3=R-star)
     */
    static int CASE_NUMBER = 1;

    /**
     * 建構子()
     */
    protected DistributedMutualExclusion() {
        Sim.init(0, Const.HEAP);
    }


    /**
     * 需要實作的方法有以下
     */
    protected abstract void initial();

    protected abstract void Process_Arrival(SimEvent event);

    protected abstract void Request_Received(SimEvent event);

    protected abstract void Reply_Received(SimEvent event);

    protected abstract void Execute_CS(SimEvent event);

    /**
     * 如果子類別有其他參數要讀入，可以overrides this method
     */
    void getSpecificParameters() {}

    /**
     * 如果子類別有其他參數要輸出，可以overrides this method
     */
    void displaySpecificParameters() {}

    /**
     * 如果子類別有其他 simulation results 要輸出，可以overrides this method
     */
    void showSpecificResults() {}



    /**
     * 啟動演算法
     */
    public void run() {
        getParameters();
        displayParameters();
        runSimulation();
        showSimulationResults();
    }
    /**
     * 讀取使用者輸入 初始化模擬所需的參數
     */
    private void getParameters() {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

        System.out.print("\nEnter the simulation parameters\n\n");

        // 讀取每一個 process 產生的頻率
        System.out.print("\nEnter the arrival rate: ");
        try {
            arrival_rate = Double.valueOf(in.readLine());
        } catch (IOException e) {
            System.err.println(e);
        }
        // 讀取 CASE_NUMBER (1 = line,2 = star,3 = R-star)
        System.out.print("\nEnter the number of case (1 = line,2 = star,3 = R-star) you want: ");
        try {
            CASE_NUMBER = Integer.valueOf(in.readLine());
        } catch (IOException e) {
            System.err.println(e);
        }

        // 如果使用者輸入的 CASE_NUMBER 不是 1、2、3，則請使用者重新輸入
        try {
            while (CASE_NUMBER != 1 && CASE_NUMBER != 2 && CASE_NUMBER != 3) {
                System.out.print("\nPlease re-enter the number of case (1 = line,2 = star,3 = R-star) you want: ");
                CASE_NUMBER = Integer.valueOf(in.readLine());
            }
        } catch (IOException e) {
            System.err.println(e);
        }

        // 如果還有要讀取與子類別其他有關的參數
        getSpecificParameters();
    }
    /**
     * 印出 模擬所設定的參數
     */
    private void displayParameters() {
        System.out.print("\nProcessing, please wait...\n");

        // 印出使用者輸入的資訊
        System.out.println("Parameters for this run:");
        System.out.println(" # of sites: " + nodeNumbers);
        System.out.println(" Arrival Rate: " + arrival_rate);
        System.out.println(" CSTime: " + CSTime);
        System.out.println(" Max Process: " + num_left);
        System.out.println(" Transmit Time: " + Trans_Time);
        System.out.println(" MAX_NODE: " + MAX_NODE);
        switch(CASE_NUMBER){
            case 1:
                System.out.println(" Case 1: line");
                break;
            case 2:
                System.out.println(" Case 2: star");
                break;
            case 3:
                System.out.println(" Case 3: R-star");
                break;
            default:
                break;
        }
        // 輸出與子類別有關的參數
        displaySpecificParameters();
    }
    /**
     * 執行模擬的主要流程，透過事件驅動的方式處理各種事件
     * (例如 PROCESS_ARRIVAL, REQUEST_RECEIVED, REPLY_RECEIVED, EXECUTE_CS)。
     * 模擬會持續進行直到完成指定的 process 數量。
     */
    private void runSimulation() {
        // 開始執行 simulation
        SimEvent event;
        initial();
        while (departures < num_left) {
            event = Sim.next_event(0.0, Const.ASYNC);
            switch (event.id) {
                case PROCESS_ARRIVAL:
                    Process_Arrival(event);
                    break;
                case REQUEST_RECEIVED:
                    Request_Received(event);
                    break;
                case REPLY_RECEIVED:
                    Reply_Received(event);
                    break;
                case EXECUTE_CS:
                    Execute_CS(event);
                    departures++;
                    break;
            }
        }
    }
    /**
     * 模擬結束後輸出統計結果
     */
    private void showSimulationResults() {
        // // simulation 結束後印出統計資訊

        // // 印出 R1 的資訊
        // // process 從產生到成功進入 critical section 的等待時間 (R1) 統計資訊
        // System.out.print("\nR1:\n");
        // System.out.println("Mean: " + response_R1.getMean());
        // System.out.println(" Max: " + response_R1.getMaximum());
        // System.out.println(" Min: " + response_R1.getMinimum());
        // System.out.println(" Variance: " + response_R1.getVariance());

        // 印出 R2 的資訊:
        // process 從提出進入 critical section 的 request 到實際進入 critical section 的等待時間 (R2) 統計資訊
        System.out.print("\nR2:\n");
        System.out.println("Mean: " + response_R2.getMean());
        System.out.println(" Max: " + response_R2.getMaximum());
        System.out.println(" Min: " + response_R2.getMinimum());
        System.out.println(" Variance: " + response_R2.getVariance());

        // // 印出 delay_time_D 的資訊
        // // critical section 被前一個 process 進入的時間與目前 process 進入的時間的差的統計資訊
        // System.out.print("\ndelay_time_D:\n");
        // System.out.println("Mean: " + delay_time_D.getMean());
        // System.out.println(" Max: " + delay_time_D.getMaximum());
        // System.out.println(" Min: " + delay_time_D.getMinimum());
        // System.out.println(" Variance: " + delay_time_D.getVariance());

        // // 印出 Total_message
        // System.out.println("\nTotal_message " + Total_message );

        // 印出 Average message
        System.out.println("\nAverage_message " + Total_message / departures);

        // // 印出 產生新的 process 所延遲的時間
        // System.out.println("\nMean of Ran Var: " + ran_var_stat.getMean());

        // 輸出與子類別有關的數據
        showSpecificResults();
    }

}
