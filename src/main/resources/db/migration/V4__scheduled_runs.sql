CREATE TABLE scheduled_runs (
    task VARCHAR(40) NOT NULL,
    execution_date DATE NOT NULL,
    PRIMARY KEY (task, execution_date)
);
