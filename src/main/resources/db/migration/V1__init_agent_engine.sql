create table agent_run (
    id varchar(64) primary key,
    task_type varchar(100) not null,
    user_input text not null,
    status varchar(32) not null,
    model_provider varchar(50),
    model_name varchar(100),
    started_at timestamp,
    ended_at timestamp,
    total_input_tokens integer not null default 0,
    total_output_tokens integer not null default 0,
    total_cost_usd numeric(12, 6) not null default 0,
    total_latency_ms integer not null default 0,
    max_turns integer not null default 12,
    current_turn integer not null default 0,
    final_output text,
    error_code varchar(100),
    error_message text,
    created_at timestamp not null,
    updated_at timestamp not null
);

create index idx_agent_run_status_created_at on agent_run(status, created_at);
create index idx_agent_run_task_type_created_at on agent_run(task_type, created_at);

create table agent_step (
    id varchar(64) primary key,
    run_id varchar(64) not null,
    turn_index integer not null,
    step_index integer not null,
    type varchar(32) not null,
    status varchar(32) not null,
    name varchar(150),
    input text,
    output text,
    input_tokens integer not null default 0,
    output_tokens integer not null default 0,
    cost_usd numeric(12, 6) not null default 0,
    latency_ms integer not null default 0,
    error_code varchar(100),
    error_message text,
    created_at timestamp not null,
    constraint fk_agent_step_run foreign key (run_id) references agent_run(id)
);

create index idx_agent_step_run_turn_step on agent_step(run_id, turn_index, step_index);
create index idx_agent_step_run_type_created_at on agent_step(run_id, type, created_at);

create table tool_call (
    id varchar(64) primary key,
    run_id varchar(64) not null,
    step_id varchar(64),
    tool_name varchar(120) not null,
    tool_input text not null,
    tool_output text,
    side_effect_level varchar(32) not null,
    requires_approval boolean not null default false,
    approved boolean,
    approval_reason varchar(255),
    started_at timestamp,
    ended_at timestamp,
    latency_ms integer not null default 0,
    status varchar(32) not null,
    error_code varchar(100),
    error_message text,
    created_at timestamp not null,
    constraint fk_tool_call_run foreign key (run_id) references agent_run(id)
);

create index idx_tool_call_run_created_at on tool_call(run_id, created_at);
create index idx_tool_call_tool_name_created_at on tool_call(tool_name, created_at);

create table eval_result (
    id varchar(64) primary key,
    run_id varchar(64) not null,
    metric_name varchar(100) not null,
    score numeric(8, 4) not null,
    passed boolean,
    evaluator_type varchar(32) not null,
    rubric_version varchar(50),
    notes text,
    created_at timestamp not null,
    constraint fk_eval_result_run foreign key (run_id) references agent_run(id)
);

create index idx_eval_result_run_metric on eval_result(run_id, metric_name);
