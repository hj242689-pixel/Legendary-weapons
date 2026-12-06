package com.mythicarms.power;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Runs small delayed server tasks. */
public final class Scheduler {
    private static final class Task {
        int delay;
        final Runnable action;

        Task(int delay, Runnable action) {
            this.delay = delay;
            this.action = action;
        }
    }

    private static final List<Task> TASKS = new ArrayList<>();

    public static void later(int delay, Runnable action) {
        TASKS.add(new Task(delay, action));
    }

    static void tick() {
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task task = it.next();
            if (--task.delay <= 0) {
                due.add(task.action);
                it.remove();
            }
        }
        due.forEach(Runnable::run);
    }

    static void clear() {
        TASKS.clear();
    }
}
