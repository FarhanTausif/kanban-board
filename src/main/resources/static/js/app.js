/*
 * Page-only behaviour: Bootstrap modals, delete confirmation, workflow state builder, and board drag-and-drop.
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

    // Ensure the current assignee/tester is an option even when removed, disabled,
    // or outside the project, so the value round-trips on save and is not silently
    // cleared (H2).
    function ensureOption(modal, selector, value, text) {
        if (!value) {
            return;
        }
        const select = modal.querySelector(selector);
        if (!select) {
            return;
        }
        const already = Array.from(select.options).some(function (option) {
            return option.value === value;
        });
        if (!already) {
            const option = document.createElement('option');
            option.value = value;
            option.textContent = text || value;
            select.appendChild(option);
        }
    }

    // Cards carry the values for the shared task edit modal, so one modal serves every card.
    document.addEventListener('show.bs.modal', function (event) {
        const button = event.relatedTarget;
        const modal = event.target;
        if (!button || !modal) {
            return;
        }

        if (modal.id === 'task-edit-modal' && button.dataset.taskId) {
            const form = modal.querySelector('form');
            if (form) {
                form.action = '/projects/' + modal.dataset.projectId + '/tasks/' + button.dataset.taskId;
            }
            setValue(modal, '#task-edit-title', button.dataset.taskTitle);
            setValue(modal, '#task-edit-description', button.dataset.taskDescription);
            setValue(modal, '#task-edit-priority', button.dataset.taskPriority);
            setValue(modal, '#task-edit-type', button.dataset.taskType);
            setValue(modal, '#task-edit-story-points', button.dataset.taskStoryPoints);
            ensureOption(modal, '#task-edit-assignee', button.dataset.taskAssigneeId,
                         button.dataset.taskAssigneeName);
            setValue(modal, '#task-edit-assignee', button.dataset.taskAssigneeId);
            ensureOption(modal, '#task-edit-tester', button.dataset.taskTesterId,
                         button.dataset.taskTesterName);
            setValue(modal, '#task-edit-tester', button.dataset.taskTesterId);
        }
    });

    // Bring the first invalid field into view when a re-rendered modal opens.
    document.addEventListener('shown.bs.modal', function (event) {
        const modal = event.target;
        const invalid = modal ? modal.querySelector('.is-invalid') : null;
        if (invalid) {
            invalid.scrollIntoView({ block: 'center' });
        }
    });

    function stateRows(builder) {
        return Array.from(builder.querySelectorAll('[data-state-row]'));
    }

    // Keep input names, ids, labels, bounds, and button states aligned after any add, move, or remove.
    function syncStateBuilder(builder) {
        const rows = stateRows(builder);
        const rowField = builder.dataset.rowField || '';
        const nameField = builder.dataset.nameField || 'workflowStateNames';
        const idField = builder.dataset.idField || '';
        const prefix = builder.dataset.rowPrefix || 'workflow-state';

        rows.forEach(function (row, index) {
            const inputId = prefix + '-' + index;
            const label = row.querySelector('[data-state-label]');
            const nameInput = row.querySelector('[data-state-name]');
            const idInput = row.querySelector('[data-state-id]');
            const up = row.querySelector('[data-move-state="up"]');
            const down = row.querySelector('[data-move-state="down"]');
            const remove = row.querySelector('[data-remove-state]');

            row.dataset.statePosition = String(index);

            if (label) {
                label.setAttribute('for', inputId);
                label.textContent = 'Workflow state ' + (index + 1) + ' name';
            }
            if (nameInput) {
                nameInput.id = inputId;
                nameInput.name = rowField
                    ? rowField + '[' + index + '].name'
                    : nameField + '[' + index + ']';
            }
            if (idInput) {
                if (rowField) {
                    idInput.name = rowField + '[' + index + '].id';
                    idInput.disabled = false;
                } else if (idField) {
                    idInput.name = idField + '[' + index + ']';
                    idInput.disabled = false;
                } else {
                    idInput.removeAttribute('name');
                    idInput.disabled = true;
                }
            }
            if (up) {
                up.disabled = index === 0;
                up.setAttribute('aria-label', 'Move state ' + (index + 1) + ' up');
            }
            if (down) {
                down.disabled = index === rows.length - 1;
                down.setAttribute('aria-label', 'Move state ' + (index + 1) + ' down');
            }
            if (remove) {
                remove.disabled = rows.length <= 1;
                remove.setAttribute('aria-label', 'Remove state ' + (index + 1));
            }
        });
    }

    function addStateRow(builder) {
        const list = builder.querySelector('[data-state-list]');
        const template = document.getElementById('workflow-state-row-template');
        if (!list || !(template instanceof HTMLTemplateElement)) {
            return;
        }
        const row = template.content.firstElementChild;
        if (!(row instanceof HTMLElement)) {
            return;
        }
        const clone = row.cloneNode(true);
        const idInput = clone.querySelector('[data-state-id]');
        if (idInput) {
            idInput.value = '';
            idInput.removeAttribute('name');
            idInput.disabled = true;
        }
        list.appendChild(clone);
        syncStateBuilder(builder);
        const nameInput = clone.querySelector('[data-state-name]');
        if (nameInput) {
            nameInput.focus();
        }
    }

    function moveStateRow(builder, button) {
        const row = button.closest('[data-state-row]');
        const list = builder.querySelector('[data-state-list]');
        if (!row || !list) {
            return;
        }
        const direction = button.getAttribute('data-move-state');
        if (direction === 'up' && row.previousElementSibling) {
            list.insertBefore(row, row.previousElementSibling);
        } else if (direction === 'down' && row.nextElementSibling) {
            list.insertBefore(row.nextElementSibling, row);
        } else {
            return;
        }
        syncStateBuilder(builder);
        const movedButton = row.querySelector('[data-move-state="' + direction + '"]');
        if (movedButton && !movedButton.disabled) {
            movedButton.focus();
        } else {
            const nameInput = row.querySelector('[data-state-name]');
            if (nameInput) {
                nameInput.focus();
            }
        }
    }

    function removeStateRow(builder, button) {
        const row = button.closest('[data-state-row]');
        const list = builder.querySelector('[data-state-list]');
        if (!row || !list || stateRows(builder).length <= 1) {
            return;
        }
        const index = stateRows(builder).indexOf(row);
        row.remove();
        syncStateBuilder(builder);
        const remaining = stateRows(builder);
        const nextRow = remaining[Math.min(index, remaining.length - 1)];
        const focusTarget = nextRow ? nextRow.querySelector('[data-state-name]') : null;
        if (focusTarget) {
            focusTarget.focus();
        }
    }

    function initStateBuilder(builder) {
        if (builder.dataset.stateBuilderReady === 'true') {
            return;
        }
        builder.dataset.stateBuilderReady = 'true';
        syncStateBuilder(builder);
        builder.addEventListener('click', function (event) {
            if (!(event.target instanceof Element)) {
                return;
            }
            const addButton = event.target.closest('[data-add-state]');
            if (addButton && builder.contains(addButton)) {
                addStateRow(builder);
                return;
            }
            const moveButton = event.target.closest('[data-move-state]');
            if (moveButton && builder.contains(moveButton)) {
                moveStateRow(builder, moveButton);
                return;
            }
            const removeButton = event.target.closest('[data-remove-state]');
            if (removeButton && builder.contains(removeButton)) {
                removeStateRow(builder, removeButton);
            }
        });
    }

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

    // --- Board drag-and-drop -------------------------------------------------
    // Dragging between columns submits the card's existing move form (append-to-end).
    // Dragging within a column submits the card's reorder form at the computed index.
    // The select + Move and arrow buttons remain the keyboard/touch fallback.

    let draggedCard = null;

    function cardsIn(column) {
        return Array.from(column.querySelectorAll('[data-task-id]'));
    }

    function removeIndicator(viewport) {
        const indicator = viewport.querySelector('[data-drop-indicator]');
        if (indicator) {
            indicator.remove();
        }
    }

    function clearDropState(viewport) {
        viewport.querySelectorAll('.is-drop-target, .is-drop-reorder').forEach(function (column) {
            column.classList.remove('is-drop-target', 'is-drop-reorder');
        });
        removeIndicator(viewport);
    }

    function dropIndexFor(column, card, clientY) {
        const others = cardsIn(column).filter(function (item) {
            return item !== card;
        });
        let index = others.length;
        for (let i = 0; i < others.length; i++) {
            const rect = others[i].getBoundingClientRect();
            if (clientY < rect.top + rect.height / 2) {
                index = i;
                break;
            }
        }
        return { index: index, beforeCard: others[index] || null };
    }

    function showIndicator(viewport, column, beforeCard) {
        removeIndicator(viewport);
        const tasks = column.querySelector('[data-column-tasks]');
        if (!tasks) {
            return;
        }
        const indicator = document.createElement('div');
        indicator.className = 'kb-drop-indicator';
        indicator.setAttribute('data-drop-indicator', '');
        indicator.setAttribute('aria-hidden', 'true');
        if (beforeCard) {
            tasks.insertBefore(indicator, beforeCard);
        } else {
            tasks.appendChild(indicator);
        }
    }

    function cleanupDrag() {
        if (draggedCard) {
            draggedCard.classList.remove('is-dragging');
        }
        document.querySelectorAll('[data-board-viewport]').forEach(clearDropState);
        draggedCard = null;
    }

    document.addEventListener('dragstart', function (event) {
        if (!(event.target instanceof Element)) {
            return;
        }
        const card = event.target.closest('[data-task-id]');
        if (!card || card.dataset.modifiable !== 'true' || card.getAttribute('draggable') === 'false') {
            event.preventDefault();
            return;
        }
        if (event.target.closest('button, a, input, select, textarea, label, form')) {
            event.preventDefault();
            return;
        }
        draggedCard = card;
        card.classList.add('is-dragging');
        if (event.dataTransfer) {
            event.dataTransfer.effectAllowed = 'move';
            event.dataTransfer.setData('text/plain', card.dataset.taskId || '');
        }
    });

    document.addEventListener('dragover', function (event) {
        if (!draggedCard || !(event.target instanceof Element)) {
            return;
        }
        const viewport = event.target.closest('[data-board-viewport]');
        if (!viewport || !viewport.contains(draggedCard)) {
            return;
        }
        const column = event.target.closest('[data-drop-state]');
        if (!column) {
            return;
        }
        event.preventDefault();
        if (event.dataTransfer) {
            event.dataTransfer.dropEffect = 'move';
        }
        const sameState = column.dataset.dropState === draggedCard.dataset.taskStateId;
        clearDropState(viewport);
        if (sameState) {
            column.classList.add('is-drop-reorder');
            const drop = dropIndexFor(column, draggedCard, event.clientY);
            showIndicator(viewport, column, drop.beforeCard);
        } else {
            column.classList.add('is-drop-target');
        }
    });

    document.addEventListener('drop', function (event) {
        if (!draggedCard || !(event.target instanceof Element)) {
            return;
        }
        const viewport = event.target.closest('[data-board-viewport]');
        const column = event.target.closest('[data-drop-state]');
        if (!viewport || !column) {
            return;
        }
        event.preventDefault();
        const card = draggedCard;
        const sameState = column.dataset.dropState === card.dataset.taskStateId;
        if (sameState) {
            const drop = dropIndexFor(column, card, event.clientY);
            const currentIndex = cardsIn(column).indexOf(card);
            const reorderForm = card.querySelector('[data-reorder-form]');
            const positionInput = reorderForm
                ? reorderForm.querySelector('[data-reorder-position]')
                : null;
            cleanupDrag();
            if (drop.index !== currentIndex && reorderForm && positionInput) {
                positionInput.value = String(drop.index);
                reorderForm.submit();
            }
            return;
        }
        const moveForm = card.querySelector('[data-move-form]');
        const select = moveForm ? moveForm.querySelector('select[name="stateId"]') : null;
        cleanupDrag();
        if (moveForm && select) {
            select.value = column.dataset.dropState;
            moveForm.submit();
        }
    });

    document.addEventListener('dragend', cleanupDrag);

    // Wire the state builders and open a modal that was re-rendered after a failed submit.
    document.addEventListener('DOMContentLoaded', function () {
        document.querySelectorAll('[data-state-builder]').forEach(initStateBuilder);

        const modal = document.querySelector('.modal[data-open="true"]');
        if (modal && window.bootstrap) {
            window.bootstrap.Modal.getOrCreateInstance(modal).show();
        }
    });
})();
