package nut.kmlab.sensor.utils;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

import nut.kmlab.sensor.entity.SensorData;


public class QueueUtils {

    // 队列用于存储采样数据
    private static BlockingQueue<List<SensorData>> dataQueue = new LinkedBlockingQueue<>();

    private ScheduledExecutorService scheduler;

    public void offer(List<SensorData> data){
        // 定时器每隔 2.56 秒采集一次数据


        if (scheduler == null) {
            scheduler = Executors.newScheduledThreadPool(1);
            scheduler.scheduleWithFixedDelay(() -> {

                try{
                Log.i("Scheduler", "Initializing scheduler...");

                // 获取当前的时间（时、分、秒）
                LocalTime currentTime = LocalTime.now();

                // 格式化时间输出，格式为 HH:mm:ss
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
                String formattedTime = currentTime.format(formatter);


                Log.i("time" , formattedTime);
                //TODO send data to python
                callPy();
                } catch (Exception e){
                    Log.e("SchedulerError", "Error occurred: " + e.getMessage());

                }
            }, 0, 2560, TimeUnit.MILLISECONDS);  // 2.56 秒的间隔
        }
    }

    public void callPy(){

        try{
            // 获取 Python 实例
            Python py = Python.getInstance();

            // 获取 Python 模块 (即 Python 文件名，不带扩展名 .py)
            PyObject pyObject = py.getModule("hello");

            // 调用 Python 函数 'say_hello' 并传递参数
            PyObject result = pyObject.callAttr("say_hello", "Android");
            String greeting = result.toString();
            System.out.println("Greeting from Python: " + greeting);

            // 传递列表给 Python 函数 'sum_numbers' 并获取结果
            List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5);
        }catch (Exception e){
            Log.e("exception", e.getMessage());
        }
    }
}