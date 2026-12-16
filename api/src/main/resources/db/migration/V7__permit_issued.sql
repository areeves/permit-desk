alter table history_entry drop constraint history_entry_action_check;
alter table history_entry add constraint history_entry_action_check
    check (action in (
        'CREATED', 'SUBMITTED', 'ROUTED', 'WITHDRAWN',
        'REVIEW_APPROVED', 'REVIEW_REJECTED', 'CHANGES_REQUESTED', 'RESUBMITTED',
        'PERMIT_ISSUED'));
