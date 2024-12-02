package nut.kmlab.sensor.constant;

import java.util.HashMap;
import java.util.Map;

public class LabelMap {

    public static final Map<Integer,String> actionMap = new HashMap(){{
        put(0,"climbingdown");
        put(1,"climbingup");
        put(2,"jumping");
        put(3,"lying");
        put(4,"running");
        put(5,"sitting");
        put(6,"standing");
        put(7,"walking");
    }};



    public static String getLabelName(Integer key){
        String val = actionMap.getOrDefault(key,null);

        // 检查 key 是否存在
        if (val != null) {
            System.out.println("The key for '" + key + "' is: " + key);
        } else {
            System.out.println("Label '" + key + "' not found.");
        }
        return val;

    }
}
