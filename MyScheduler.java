//Authors Killian Sullivan, Ezra Cooper, Danny Clemens


import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.PriorityQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.Comparator;

public class MyScheduler implements Runnable {
    private LinkedBlockingQueue<Job> incomingQueue;
    private LinkedBlockingQueue<Job> outgoingQueue;

    private int numJobs;
    private String property;

    public MyScheduler(int numJobs, String property) {
        // Initialize fields
        this.numJobs = numJobs;
        this.property = property;
        this.incomingQueue = new LinkedBlockingQueue<>();
        this.outgoingQueue = new LinkedBlockingQueue<>(1);


    }

    public LinkedBlockingQueue<Job> getOutgoingQueue() {
        return outgoingQueue;
    }

    public LinkedBlockingQueue<Job> getIncomingQueue() {
        return incomingQueue;
    }

    @Override
    public void run() {
        try {
            // Process jobs based on the specified property
            if (property.equals("avg wait")) {
                processJobsByAvgWait();
            }else if (property.equals("deadlines")) {
            }else{
                processJobsByMaxWait();
            }
        } catch (InterruptedException e) {
            // Handle interruption if needed
            Thread.currentThread().interrupt();
        }
    }

    private void processJobsByAvgWait() throws InterruptedException{
        PriorityBlockingQueue<Job> priorityQueue = new PriorityBlockingQueue<>(numJobs,Comparator.comparing(Job::getLength));
        
        Thread in= new Thread(() -> {
            try {
                for(int i = 0; i < numJobs; i++) {
                    priorityQueue.put(incomingQueue.take()); // Adds job to priorityQueue, may block if full
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupted status
            }

        });

        in.start();

        Thread out= new Thread(() -> {
            try{
                for(int i = 0; i < numJobs; i++) {
                    outgoingQueue.put(priorityQueue.take());
                }
            }catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupted status
                System.err.println("Output thread interrupted: " + e.getMessage());
            }
        });
        
        out.start();
    }

    private void processJobsByCombined() throws InterruptedException{
        PriorityBlockingQueue<Job> priorityQueue = new PriorityBlockingQueue<>(numJobs,Comparator.comparing(Job::getWaitTime));
        
        Thread in= new Thread(() -> {
            try {
                for(int i = 0; i < numJobs; i++) {
                    priorityQueue.put(incomingQueue.take()); // Adds job to priorityQueue, may block if full
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupted status
            }

        });
        in.start();

        Thread out= new Thread(() -> {
            try{
                for(int i = 0; i < numJobs; i++) {
                    outgoingQueue.put(priorityQueue.take());
                }
            }catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupted status
                System.err.println("Output thread interrupted: " + e.getMessage());
            }
        }); 
        out.start();
    }

    private void processJobsByDeadline() throws InterruptedException{
        PriorityBlockingQueue<Job> priorityQueue = new PriorityBlockingQueue<>(numJobs,Comparator.comparing(Job::getDeadline));
                
        Thread in= new Thread(() -> {
            try {
                for(int i = 0; i < numJobs; i++) {
                    priorityQueue.put(incomingQueue.take());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupted status
                System.err.println("Input thread interrupted: " + e.getMessage());
            }
        });
        
        in.start();

        Thread out= new Thread(() -> {
            long lastTime = 0;
            BlockingQueue<Job> wasteQueue = new LinkedBlockingQueue<>();
            try{
                for(int i = 0; i < numJobs; i++){//taking all jobs off of the priority queue and putting them onto outgoing or waste
                        //System.out.printf(" Job Deadline %d | Current Time %d | Difference between the two:  %d | Job Length %d\n",job.getDeadline(),System.currentTimeMillis(),(job.getDeadline()- System.currentTimeMillis() ),job.getLength());
                        Job job = priorityQueue.take();
                        if (System.currentTimeMillis()+job.getLength()+lastTime < job.getDeadline() ) {
                            lastTime = job.getLength();
                            outgoingQueue.put(job); //job hasn't reached deadline and has time to complete it
                        } else {
                            // Job has reached it's deadline add it to waste
                            wasteQueue.put(job);
                        }       
                    }                      
                while(!wasteQueue.isEmpty()) {//after iterating through all incoming jobs go through waste
                    //System.out.printf("Jobs Done \n");
                    outgoingQueue.put(wasteQueue.take());                                             
                }
            }catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupted status
                System.err.println("output thread interrupted: " + e.getMessage());
            }
        });
        out.start();

    }

    private void processJobsByMaxWait() throws InterruptedException {
        for(int i = 0; i < numJobs; i ++){
            outgoingQueue.put(incomingQueue.take());
        }
    }

    
}