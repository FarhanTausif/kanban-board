/*
 * Page-only behaviour: Bootstrap modals and delete confirmation.
 * Mutations stay as plain form POSTs; no business rules live here (PLAN.md §5).
 */
(function () {
    'use strict';

    function setValue(modal, selector, value) {
        const field = modal.querySelector(selector);
        if (field) {
            field.value = value == null ? '' : value;
        }
    }

    // Cards carry the values for the shared edit modals, so one modal serves every card.
    document.addEventListener('show.bs.modal', function (event) {
        const button = event.relatedTarget;
        const modal = event.target;
        if (!button || !modal) {
            return;
        }

        if (modal.id === 'project-edit-modal' && button.dataset.projectId) {
            const form = modal.querySelector('form');
            if (form) {
                form.action = '/projects/' + button.dataset.projectId;
            }
            setValue(modal, '#project-edit-name', button.dataset.projectName);
            setValue(modal, '#project-edit-prefix', button.dataset.projectPrefix);
            setValue(modal, '#project-edit-description', button.dataset.projectDescription);
        }

        if (modal.id === 'task-edit-modal' && button.dataset.taskId) {
            const form = modal.querySelector('form');
            if (form) {
                form.action = '/projects/' + modal.dataset.projectId + '/tasks/' + button.dataset.taskId;
            }
            setValue(modal, '#task-edit-title', button.dataset.taskTitle);
            setValue(modal, '#task-edit-description', button.dataset.taskDescription);
            setValue(modal, '#task-edit-priority', button.dataset.taskPriority);
        }
    });

    // Confirmation text (including the project task count) comes from data-confirm.
    document.addEventListener('submit', function (event) {
        const form = event.target;
        if (!(form instanceof HTMLFormElement)) {
            return;
        }
        const message = form.dataset.confirm;
        if (message && !window.confirm(message)) {
            event.preventDefault();
        }
    });

    // A failed submit re-renders the page with the modal already open.
    document.addEventListener('DOMContentLoaded', function () {
        const modal = document.querySelector('.modal[data-open="true"]');
        if (modal && window.bootstrap) {
            window.bootstrap.Modal.getOrCreateInstance(modal).show();
        }
    });
})();
