import java.util.LinkedList;
import java.util.Queue;

import simpack.Sim;
import simpack.SimEvent;

public class Raymond extends DistributedMutualExclusion{
    // 指向 Token 方向的父節點；若 NEAR[i] = i 代表節點 i 目前持有 Token
    private final int[] NEAR = new int[MAX_NODE];

    // 每個節點本地的 Process 等待佇列（用於統計 R1, R2 等待時間）
    private final Queue<ProcessTimeInfo>[] wait_queue = new Queue[MAX_NODE];

    // Raymond 演算法中每個節點的請求佇列（存放請求 Token 的節點 ID，對應 EQ / DQ）
    private final Queue<Integer>[] raymond_queue = new Queue[MAX_NODE];

    // 記錄節點是否正在等待進入 CS，或正在執行 CS
    private final boolean[] requesting = new boolean[MAX_NODE];
    private final boolean[] executing = new boolean[MAX_NODE];

    // 記錄上一次進入 CS 的時間（用於計算 delay_time_D）
    private double save_time = 0;
    
    public Raymond() {
        for (int i = 0; i < MAX_NODE; i++) {
            wait_queue[i] = new LinkedList<>();
            raymond_queue[i] = new LinkedList<>();
        }
    }

    @Override 
    protected void initial(){
        switch(CASE_NUMBER){
            case 1: // 直線型 
                NEAR[0] = 0;
                for (int i = 1; i < nodeNumbers; i++) {
                    NEAR[i] = i - 1;
                }
                break;
            case 2: // 星型 1~20 -> 0
                NEAR[0] = 0;
                for (int i = 1; i < nodeNumbers; i++) {
                    NEAR[i] = 0;
                }
                break;
            case 3: // R-star 1~4 -> 0 5~8 -> 1 9~12 -> 2 13~16 -> 3 17~20 -> 4
                NEAR[0] = 0;
                for (int i = 1; i < nodeNumbers; i++) {
                    NEAR[i] = (i - 1) / 4;
                }
                break;
                
        }
        SimEvent event;
        for (int i = 0; i < nodeNumbers; i++) {
            event = new SimEvent();

            // id 記錄 event 的狀態
            event.id = PROCESS_ARRIVAL;

            // event.token.attr[0] 記錄 產生 process 的 node 的號碼
            event.token.attr[0] = i;

            Sim.schedule(event, Sim.expntl(arrival_rate));
        }

    }
    // 生出一個需求的情況
    @Override
    protected void Process_Arrival(SimEvent event) {
        // attr[0] 記錄 node 的號碼
        int NodeId = (int) event.token.attr[0];
        wait_queue[NodeId].add(new ProcessTimeInfo(Sim.time()));
        // 如果 waiting queue 是空的且 node 沒有要求進入 critical section
        // 則將新產生的 process 放入 waiting queue，並由 node 送出 request
        // 要求進入 critical section
        if (wait_queue[NodeId].size() == 1) {
            wait_queue[NodeId].add(new ProcessTimeInfo(Sim.time()));
            Request_CS(NodeId);
        }

        // 呼叫 exponential 函數設定產生下一個新的 process 所要延遲的時間
        double new_process_delay_time = Sim.expntl(arrival_rate);

        // 將產生新的 process 所延遲的時間加入統計
        ran_var_stat.add(new_process_delay_time);

        // 為目前的 node 產生一個新的 process
        event = new SimEvent();
        event.id = PROCESS_ARRIVAL;
        event.token.attr[0] = NodeId;
        Sim.schedule(event, new_process_delay_time);
    }
    // 別的鄰居向我發送 Request 來要 Token
    @Override
    protected void Request_Received(SimEvent event) {
        // 誰寄的 (X)，我是誰(S)
        int X = (int) event.token.attr[0];
        int S = (int) event.token.attr[2];

        // 先把請求者 X 放進自己的本地佇列排隊 (EQ)
        raymond_queue[S].add(X);

        // 判斷自己目前的角色&狀態：
        if (NEAR[S] == S && !requesting[S] && !executing[S]) {
            // 有Token，而且現在完全閒置沒在用 CS
            NEAR[S] = raymond_queue[S].poll(); // 取出排第一的人（就是剛剛的 X），並反轉指標指向他
            sendToken(S, NEAR[S]);             // 立刻把 Token 傳給他

            // 若佇列裡還有其他人，順便發個 Request 提醒他用完要還
            if (!raymond_queue[S].isEmpty()) {
                sendRequest(S, NEAR[S]);
            }
        } else if (NEAR[S] != S && raymond_queue[S].size() == 1) {
            // 自己也沒有 Token，只是樹狀路徑上的中間轉運站
            // 只有當佇列「從空變成 1」時，才需要代替下游向我的父節點 (NEAR[S]) 轉發 Request
            sendRequest(S, NEAR[S]);
        }
    }
    //收到token的時候
    @Override
    protected void Reply_Received(SimEvent event) {
        // 哪個節點收到了 Token (S)
        int S = (int) event.token.attr[2];

        // 從自己的本地佇列最前端取出最優先的人，並更新父節點指標 (DQ)
        NEAR[S] = raymond_queue[S].poll();

        // 3. 判斷這顆 Token 是留給自己用，還是要繼續往下游轉交：
        if (NEAR[S] == S) {
            // 取出來的人是自己 (NEAR[S] == S)
            // 代表自己正式成為新的樹根 (Token Holder)，準備進入 CS
            requesting[S] = false;
            executing[S] = true;
            scheduleExecuteCS(S);
        } else {
            // 取出來的是別的下游鄰居 (NEAR[S] != S)
            // 代表只是中間轉運站，必須把 Token 繼續傳給他（此時 NEAR[S] 也已完成指標反轉）
            sendToken(S, NEAR[S]);

            // 如果把 Token 轉交出去後，自己的佇列裡「還有其他人（或自己）」在排隊，
            // 必須立刻補送一個 Request 給這位新持有者，預約把 Token 要回來！
            if (!raymond_queue[S].isEmpty()) {
                sendRequest(S, NEAR[S]);
            }
        }
    }
    // token 用完準備要丟給別人的時候
    @Override
    protected void Execute_CS(SimEvent event) {
        // 取得剛剛完成 CS 的節點編號 (S)
        int S = (int) event.token.attr[0];

        // 結算模擬器統計數據
        ProcessTimeInfo p = wait_queue[S].element();
        response_R1.add(Sim.time() - p.getArrivalTime());
        response_R2.add(Sim.time() - p.getCriticalSectionAdmissionTime());
        delay_time_D.add(Sim.time() - save_time);
        save_time = Sim.time();

        // 將這筆已完成的本地工作從 wait_queue 移除
        wait_queue[S].remove();

        // 累加本次 CS 消耗的訊息總數並歸零暫存器
        Total_message += message_temp;
        message_temp = 0;

        // 標記自己已離開 CS
        executing[S] = false;

        // Release Phase（釋放階段）：若 raymond_queue 有人在排隊，把 Token 傳給第一位
        if (!raymond_queue[S].isEmpty()) {
            NEAR[S] = raymond_queue[S].poll(); // 取出最優先者，同時反轉指標指向他
            sendToken(S, NEAR[S]);             // 傳送 Token

            // 若傳完後佇列裡還有其他人，補送一個 Request 預約把 Token 要回來
            if (!raymond_queue[S].isEmpty()) {
                sendRequest(S, NEAR[S]);
            }
        }

        // 4. 若自己本地 wait_queue 還有下一筆排隊的工作，現在才發起新一輪請求
        if (!wait_queue[S].isEmpty()) {
            Request_CS(S);
        }
    }
    void Request_CS(int S) {
        // 記錄這筆 process 正式開始參與競爭的時間（用來算 R2 等待時間）
        wait_queue[S].peek().setCriticalSectionAdmissionTime(Sim.time());
        requesting[S] = true;

        if (NEAR[S] != S) {
            // 情況 A：自己手上沒有 Token -> 把自己放進 raymond_queue (EQ)
            raymond_queue[S].add(S);
            // 只有當佇列原本是空的（加入後長度剛好為 1）時，才需要向父節點發送 Request
            if (raymond_queue[S].size() == 1) {
                sendRequest(S, NEAR[S]);
            }
        } else {
            // 情況 B：自己手上已經有 Token（且目前無人執行 CS）-> 直接進入 CS
            requesting[S] = false;
            executing[S] = true;
            scheduleExecuteCS(S);
        }
    }
    // 排程進入 CS（延遲 CSTime 秒後執行）
    void scheduleExecuteCS(int nodeId) {
        SimEvent event = new SimEvent();
        event.id = EXECUTE_CS;
        event.token.attr[0] = nodeId;
        Sim.schedule(event, CSTime);
    }

    // 發送 Request 訊息（累計 1 筆訊息）
    void sendRequest(int from, int to) {
        if (from == to) return;
        SimEvent event = new SimEvent();
        event.id = REQUEST_RECEIVED;
        event.token.attr[0] = from;
        event.token.attr[2] = to;
        Sim.schedule(event, Trans_Time);
        message_temp += 1;
    }

    // 發送 Token 訊息
    void sendToken(int from, int to) {
        if (from == to) return;
        SimEvent event = new SimEvent();
        event.id = REPLY_RECEIVED; // 借用 REPLY_RECEIVED 代表收到 Token
        event.token.attr[0] = from; // sender
        event.token.attr[2] = to; // receiver
        Sim.schedule(event, Trans_Time);
        message_temp += 1;
    }
}
