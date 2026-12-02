package tasklist;

import java.time.LocalDate;

public class RepeatingTask extends TaskListAbstract {

	public RepeatingTask(String taskName, String taskDescription, LocalDate dueDate) {
	    super(taskName, taskDescription, dueDate);
	}

    public String getStatus() { return taskStatus; }

    @Override
    public String getDetails() {
        return "[Repetitiva] " + taskName;
    }
}