package com.nova.smart.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Nhãn trục biểu đồ. JavaFX gộp các điểm trùng nhãn nên mỗi điểm cần một nhãn riêng. */
public final class ChartLabels {
    private ChartLabels() {}

    /** Giữ nguyên thứ tự; nhãn lặp lại được thêm số thứ tự, ví dụ "Táo" rồi "Táo (2)". */
    public static List<String> unique(List<String> labels) {
        Set<String> used = new HashSet<>();
        List<String> result = new ArrayList<>();
        for (String label : labels) {
            String candidate = label;
            int number = 2;
            while (!used.add(candidate)) {
                candidate = label + " (" + number + ")";
                number++;
            }
            result.add(candidate);
        }
        return result;
    }
}
