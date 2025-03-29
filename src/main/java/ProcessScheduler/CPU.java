package ProcessScheduler;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * CPU thread. Runs a python script for a given PCB.
 * 
 */
public class CPU extends Thread {
	/**
	 * Instance fields used in constructor for parsing in other objects
	 */
    private boolean running = true; //if CPU is actively executing a process
    private ProcessControlBlock PCB = null;
    private EventLog log = null;

    public CPU(ProcessControlBlock PCB, EventLog log) {
        this.PCB = PCB;
        this.log = log;
    }

    public void run() {
        long startTime = System.currentTimeMillis();
        PCB.setState("running");
        ProcessBuilder pb = new ProcessBuilder("/usr/bin/python3", PCB.getProcessPath());
        try {
            Process process = pb.start();
            Thread.sleep(PCB.getCPUBurstTime());
            process.waitFor();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder outputBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                outputBuilder.append(line);
            }
            PCB.setPCBResult(outputBuilder.toString());
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
        PCB.setExecutionTime();
        PCB.setState("terminated");
        log.add(PCB.getPID() + ": Complete, Context Switches: " + PCB.getContextSwitches() + ", Output: " + PCB.getPCBResult());
        running = false;
    }

    public ProcessControlBlock getPCB() {
        return this.PCB;
    }

    public boolean getRunning() {
        return this.running;
    }
}
