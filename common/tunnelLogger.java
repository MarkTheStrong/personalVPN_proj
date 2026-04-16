package common;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;


// imports


/**-----------------
 * Name: tunnelLogger
 * desc: different log levels and listener support for ui integration its a beginner logger class
 -------------------*/
public class tunnelLogger {
    public enum Level{
        INFO,WARN,ERROR
    }


    private static final List<Consumer<String>> listeners= new ArrayList<>();

    
    /**
     * logs message at specified level formats it with time 
     * @param level
     * @param message
     */
    public static void log(Level level, String message){
        String formatted= 
            "[" + LocalDateTime.now() + "]" 
            + "["+level+"]"
            + message;
        System.out.println(formatted);

        for (Consumer<String> listener: listeners){
            listener.accept(formatted);
        }
    }

    //for info
    public static void info(String message){
        log(Level.INFO,message);
    }
    //for warnings 
    public static void warn(String message){
        log(Level.WARN, message);
    }
    //for errors
    public static void error(String message){
        log(Level.ERROR, message);
    }

    // regtisters a listener to recieve messages
    public static void registerListener(
        Consumer<String> listener){
        listeners.add(listener);
        
    }
    
    
}
