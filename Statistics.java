class Statistics {
    /**
     * 所有數的最大值
     */
    private double max;
    /**
     * 所有數的最小值
     */
    private double min;
    /**
     * 所有數的總和
     */
    private double total;
    /**
     * 所有數的平方和
     */
    private double sqr_total;
    /**
     * 所有數的個數
     */
    private int count;

    public Statistics() {
        max = min = total = sqr_total = 0.0;
        count = 0;
    }

    /**
     * 新增一個統計資料
     * @param value 一個要加入統計計算且不小於零的值
     */
    public void add(double value) {
        // 由於要統計的資料不會小於 0，所以傳入比 0 小的數是錯誤的
        assert (value > 0) : "statistic.add(value) is less than 0";

        // min 先設成等於第一個加入的數
        if (++count == 1)
            min = value;

        // 更新最大值與最小值
        if (value > max)
            max = value;
        else if (value < min)
            min = value;

        // 將 value 平方後加入 sqr_total
        sqr_total += value * value;

        // 將 value 的值加入 total
        total += value;
    }

    /**
     * 回傳統計資料的平均值
     * @return 回傳統計資料的平均值
     */
    public double getMean() {return (total / count);}

    /**
     * 回傳統計資料的最大值
     * @return 回傳統計資料的最大值
     */
    public double getMaximum() {return max;}

    /**
     * 回傳統計資料的最小值
     * @return 回傳統計資料的最小值
     */
    public double getMinimum() {return min;}

    /**
     * 回傳統計資料的變異數
     * @return 回傳統計資料的變異數
     */
    double getVariance() {
        // variance（變異數）的公式
        return sqr_total / count - getMean() * getMean();
    }
}
