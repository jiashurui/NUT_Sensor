package nut.kmlab.sensor.utils;

import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;

public class CallPy {

    public static int call() throws UnsupportedEncodingException {
        try {
            // 定义 Python 可执行文件的路径和脚本路径
            String pythonExecutable = "python3";  // 或 "python"，取决于系统环境
            String scriptPath = "script.py";

            // 定义传递给 Python 脚本的参数
            String[] scriptArgs = {"10", "20", "30"};

            // 创建命令列表
            String[] command = new String[2 + scriptArgs.length];
            command[0] = pythonExecutable;
            command[1] = scriptPath;
            System.arraycopy(scriptArgs, 0, command, 2, scriptArgs.length);

            // 打印要执行的命令（可选）
            System.out.println("执行命令：" + Arrays.toString(command));

            // 创建 ProcessBuilder 实例
            ProcessBuilder pb = new ProcessBuilder(command);

            // 启动进程
            Process process = pb.start();

            // 读取 Python 脚本的标准输出
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), "utf-8"));
            String line;
            System.out.println("Python 脚本输出：");
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }

            // 读取 Python 脚本的错误输出（可选）
            BufferedReader errorReader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream(), "utf-8"));
            String errorLine;
            while ((errorLine = errorReader.readLine()) != null) {
                System.err.println("错误：" + errorLine);
            }

            // 等待进程结束并获取退出码
            int exitCode = process.waitFor();
            System.out.println("Python 脚本退出码：" + exitCode);

        } catch (Exception e) {
            Log.e("call-py" , e.toString());
        }

        return 1;
    }
}
