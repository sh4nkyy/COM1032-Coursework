package ProcessScheduler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Queue;

public class Scheduler {
    private String schedulerAlgorithm = null;
    private long timeQuantum = 0;
    private boolean quantumExpired = false;
    private Queue<ProcessControlBlock> readyQueue = null;
    private EventLog log = null;

    public Scheduler(Queue<ProcessControlBlock> readyQueue, String schedulerAlgorithm, long timeQuantum, EventLog log) {
        this.log = log;
        this.schedulerAlgorithm = schedulerAlgorithm;
        this.timeQuantum = timeQuantum;
        this.readyQueue = readyQueue;
    }

    public String getAlgorithm() {
        return this.schedulerAlgorithm;
    }

    public long getQuantum() {
        return this.timeQuantum;
    }

    public boolean getQuantumExpired() {
        return this.quantumExpired;
    }

    public Queue<ProcessControlBlock> getReadyQueue() {
        return readyQueue;
    }

    public EventLog getLog() {
        return log;
    }

    /**
	 * Method to add a pcb to ready queue. 
	 * 
	 * @param PCB
	 */
    public synchronized void addToReadyQueue(ProcessControlBlock PCB) {
        getReadyQueue().add(PCB);
    }

    /**
	 * Method to run algorithm corresponding to what the runtime arguments specify.
	 */
    public int runAlgorithm() {
        if (getAlgorithm().equalsIgnoreCase("FCFS")) {
            FCFS();
            return 1;
        } else if (getAlgorithm().equalsIgnoreCase("RR")) {
            RR();
            return 2;
        } else if (getAlgorithm().equalsIgnoreCase("Priority")) {
            priorityScheduling();
            return 3;
        }
        return -1;
    }

    public void priorityScheduling() {
        synchronized (readyQueue) {
            ArrayList<ProcessControlBlock> list = new ArrayList<>(readyQueue);
            Collections.sort(list, new Comparator<ProcessControlBlock>() {
                public int compare(ProcessControlBlock p1, ProcessControlBlock p2) {
                    int cmp = Integer.compare(p2.getPriority(), p1.getPriority());
                    if (cmp == 0) {
                        return Long.compare(p1.getArrivalTime(), p2.getArrivalTime());
                    }
                    return cmp;
                }
            });
            readyQueue.clear();
            readyQueue.addAll(list);
        }
        FCFS();
    }

    /**
     * First Come First Served algorithm.
     */
    public void FCFS() {
        while (!readyQueue.isEmpty()) {
            ProcessControlBlock pcb = null;
            synchronized (readyQueue) {
                pcb = readyQueue.poll();
            }
            if (pcb != null) {
                CPU cpu = new CPU(pcb, log);
                cpu.start();
                try {
                    cpu.join();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Round Robin algorithm
     */
    public void RR() {
        while (!readyQueue.isEmpty()) {
            ProcessControlBlock pcb;
            synchronized (readyQueue) {
                pcb = readyQueue.poll();
            }
            if (pcb != null) {
                if (pcb.getCPUBurstTime() > timeQuantum) {
                    final long burstBefore = pcb.getCPUBurstTime();
                    CPU cpu = new CPU(pcb, log) {
                        @Override
                        public void run() {
                            long start = System.currentTimeMillis();
                            pcb.setState("running");
                            try {
                                Thread.sleep(timeQuantum);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                            long remaining = burstBefore - timeQuantum;
                            pcb.setCPUBurstTime(remaining);
                            log.add(pcb.getPID() + ": Quantum exceeded");
                        }
                    };
                    cpu.start();
                    try {
                        cpu.join();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                    if (pcb.getCPUBurstTime() > 0) {
                        pcb.addContextSwitch();
                        synchronized (readyQueue) {
                            readyQueue.add(pcb);
                        }
                    } else {
                        CPU cpuFinal = new CPU(pcb, log);
                        cpuFinal.start();
                        try {
                            cpuFinal.join();
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    }
                } else {
                    CPU cpu = new CPU(pcb, log);
                    cpu.start();
                    try {
                        cpu.join();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}
