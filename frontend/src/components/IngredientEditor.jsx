import { useState } from 'react'
import { MoveUp, MoveDown, GripVertical } from 'lucide-react'
import NewIngredientForm from './NewIngredientForm'
import { UNIT_OPTIONS } from '../constants/unitOptions'

function IngredientEditor({
    ingredient,
    showValidationErrors = false,
    availableIngredients = [],
    availableIngredientCategories = [],
    onIngredientCreated,
    onIngredientCategoryCreated,
    onChange,
    onRemove,
    onMoveUp,
    onMoveDown,
    canMoveUp=false,
    canMoveDown=false,
    onDragStart,
    onDragOver,
    onDrop,
    onDragEnd,
    isDragging = false,
    isDragOver = false
}) {
    const [creatingIngredient, setCreatingIngredient] = useState(false)
    const [creatingSubstitutionIngredient, setCreatingSubstitutionIngredient] = useState(null)
    const [newSubstitutionIngredientName, setNewSubstitutionIngredientName] = useState('')
    const isUnmatched = showValidationErrors && !ingredient.ingredientId && !creatingIngredient
    const [showSubstitutions, setShowSubstitutions] = useState(
        (ingredient.substitutions ?? []).length > 0
    )

    const hasInvalidSubstitution = showValidationErrors &&
        (ingredient.substitutions || []).some(
            (substitution) => !substitution.ingredientId
        )

    const updateField = (field, value) => {
        onChange({
            ...ingredient,
            [field]: value,
        })
    }

    const updateSubstitution = (index, field, value) => {
        const substitutions = [...(ingredient.substitutions || [])]

        substitutions[index] = {
            ...substitutions[index],
            [field]: value
        }

        updateField('substitutions', substitutions)
    }

    return (
        <div
            className={`ingredient-row ${isDragging ? 'dragging' : ''} ${isDragOver ? 'drag-over' : ''}`}
            onDragOver={onDragOver}
            onDrop={onDrop}
        >
            <div className="ingredient-main-fields">
                <span
                    className="drag-handle"
                    draggable="true"
                    onDragStart={onDragStart}
                    onDragEnd={onDragEnd}
                >
                    <GripVertical size={16} />
                </span>

                <input
                    type="number"
                    value={ingredient.quantity ?? ''}
                    onChange={(event) =>
                        updateField(
                            'quantity',
                            event.target.value === ''
                                ? null
                                : Number(event.target.value)
                        )
                    }
                    placeholder="Qty"
                />

                <select
                    className={!ingredient.unit ? 'placeholder-selected' : ''}
                    value={ingredient.unit ?? ''}
                    onChange={(event) =>
                        updateField(
                            'unit',
                            event.target.value || null
                        )
                    }
                >
                    <option value="" disabled>Unit</option>

                    {UNIT_OPTIONS.map((unit) => (
                        <option key={unit.value} value={unit.value}>
                            {unit.label}
                        </option>
                    ))}
                </select>

                <input
                    type="number"
                    value={ingredient.alternativeQuantity ?? ''}
                    onChange={(event) =>
                        updateField(
                            'alternativeQuantity',
                            event.target.value === ''
                                ? null
                                : Number(event.target.value)
                        )
                    }
                    placeholder="Alt qty"
                />

                <select
                    className={!ingredient.alternativeUnit ? 'placeholder-selected' : ''}
                    value={ingredient.alternativeUnit ?? ''}
                    onChange={(event) =>
                        updateField(
                            'alternativeUnit',
                            event.target.value || null
                        )
                    }
                >
                    <option value="" disabled>Unit</option>

                    {UNIT_OPTIONS.map((unit) => (
                        <option key={unit.value} value={unit.value}>
                            {unit.label}
                        </option>
                    ))}
                </select>

                <input
                    type="text"
                    value={ingredient.ingredientName ?? ''}
                    onChange={(event) =>
                        updateField(
                            'ingredientName',
                            event.target.value
                        )
                    }
                    placeholder="Ingredient"
                />

                <input
                    className="ingredient-preparation"
                    type="text"
                    value={ingredient.preparation ?? ''}
                    onChange={(event) =>
                        updateField(
                            'preparation',
                            event.target.value || null
                        )
                    }
                    placeholder="Preparation"
                />

                <input
                    className="ingredient-note"
                    type="text"
                    value={ingredient.note ?? ''}
                    onChange={(event) =>
                        updateField(
                            'note',
                            event.target.value || null
                        )
                    }
                    placeholder="Note"
                />

                <label className="ingredient-optional">
                    <input
                        type="checkbox"
                        checked={ingredient.optional ?? false}
                        onChange={(event) =>
                            updateField(
                                'optional',
                                event.target.checked
                            )
                        }
                    />
                    Optional
                </label>

                <div className="ingredient-actions">
                    <button
                        type="button"
                        className="move-ingredient-button"
                        onClick={onMoveUp}
                        disabled={!canMoveUp}
                        aria-label="Move ingredient up"
                    >
                        <MoveUp size={14} />
                    </button>

                    <button
                        type="button"
                        className="move-ingredient-button"
                        onClick={onMoveDown}
                        disabled={!canMoveDown}
                        aria-label="Move ingredient down"
                    >
                        <MoveDown size={14} />
                    </button>

                    <button
                        type="button"
                        className="remove-ingredient-button"
                        onClick={onRemove}
                    >
                        Remove
                    </button>
                </div>
            </div>

            <div className="ingredient-secondary-controls">
                <button
                    type="button"
                    className="add-item-button toggle-substitutions-button"
                    onClick={() => setShowSubstitutions((current) => !current)}
                >
                    {showSubstitutions ? 'Hide substitutions' : 'Add substitutions'}
                </button>
                <select
                    className={`ingredient-match-select ${
                        !ingredient.ingredientId ? 'placeholder-selected' : ''
                    }`}
                    value={ingredient.ingredientId ?? ''}
                    onChange={(event) => {
                        const value = event.target.value

                        if (value === 'new') {
                            setCreatingIngredient(true)
                            updateField('ingredientId', null)
                            return
                        }

                        setCreatingIngredient(false)

                        updateField(
                            'ingredientId',
                            value ? Number(value) : null
                        )
                    }}
                >

                    <option value="" disabled>Match ingredient</option>

                    {availableIngredients.map((availableIngredient) => (
                        <option
                            key={availableIngredient.id}
                            value={availableIngredient.id}
                        >
                            {availableIngredient.name}
                        </option>
                    ))}

                    <option value="new">+ Create new ingredient</option>
                </select>
            </div>

            {isUnmatched && (
                <p className="form-error ingredient-error">
                    Select an existing ingredient or create one.
                </p>
            )}

            {creatingIngredient && (
                <NewIngredientForm
                    initialName={ingredient.ingredientName ?? ''}
                    initialUnit={ingredient.defaultUnit ?? ingredient.unit ?? ''}
                    availableIngredientCategories={availableIngredientCategories}
                    onIngredientCreated={(createdIngredient) => {
                        onIngredientCreated(createdIngredient)
                        updateField('ingredientId', createdIngredient.id)
                        setCreatingIngredient(false)
                    }}
                    onIngredientCategoryCreated={onIngredientCategoryCreated}
                    onCancel={() => setCreatingIngredient(false)}
                />
            )}

            {showSubstitutions && (
                <div className="ingredient-substitutions">
                    {(ingredient.substitutions || []).map((substitution, index) => (
                        <div key={index} className="substitution-row">
                            <input
                                type="text"
                                value={substitution.name ?? substitution.ingredientName ?? ''}
                                placeholder="Substitute ingredient"
                                onChange={(event) => {
                                    updateSubstitution(index, 'name', event.target.value)
                                }}
                            />

                            <input
                                type="number"
                                value={substitution.quantity ?? ''}
                                placeholder="Qty"
                                onChange={(event) =>
                                    updateSubstitution(
                                        index,
                                        'quantity',
                                        event.target.value === '' ? null : Number(event.target.value)
                                    )
                                }
                            />

                            <select
                                className={!substitution.unit ? 'placeholder-selected' : ''}
                                value={substitution.unit || ''}
                                onChange={(event) =>
                                    updateSubstitution(index, 'unit', event.target.value || null)
                                }
                            >
                                <option value="" disabled>Unit</option>

                                {UNIT_OPTIONS.map((unit) => (
                                    <option key={unit.value} value={unit.value}>
                                        {unit.label}
                                    </option>
                                ))}
                            </select>

                            <input
                                type="text"
                                value={substitution.preparation || ''}
                                placeholder="Preparation"
                                onChange={(event) =>
                                    updateSubstitution(index, 'preparation', event.target.value || null)
                                }
                            />

                            <input
                                type="text"
                                value={substitution.note || ''}
                                placeholder="Note"
                                onChange={(event) =>
                                    updateSubstitution(index, 'note', event.target.value || null)
                                }
                            />

                            <select
                                className={`ingredient-match-select ${
                                    !substitution.ingredientId ? 'placeholder-selected' : ''
                                }`}
                                value={substitution.ingredientId ?? ''}
                                onChange={(event) => {
                                    const value = event.target.value

                                    if (value === 'new') {
                                        setNewSubstitutionIngredientName(
                                            substitution.name ?? substitution.ingredientName ?? ''
                                        )
                                        setCreatingSubstitutionIngredient(index)
                                        updateSubstitution(index, 'ingredientId', null)
                                        return
                                    }

                                    setCreatingSubstitutionIngredient(null)
                                    updateSubstitution(
                                        index,
                                        'ingredientId',
                                        value ? Number(value) : null
                                    )
                                }}
                            >
                                <option value="" disabled>Match ingredient</option>

                                {availableIngredients.map((availableIngredient) => (
                                    <option
                                        key={availableIngredient.id}
                                        value={availableIngredient.id}
                                    >
                                        {availableIngredient.name}
                                    </option>
                                ))}

                                <option value="new">+ Create new ingredient</option>

                            </select>

                            {creatingSubstitutionIngredient === index && (
                                <NewIngredientForm
                                    initialName={newSubstitutionIngredientName}
                                    initialUnit={substitution.defaultUnit ?? substitution.unit ?? ''}
                                    availableIngredientCategories={availableIngredientCategories}
                                    onIngredientCreated={(createdIngredient) => {
                                        onIngredientCreated(createdIngredient)
                                        updateSubstitution(index, 'ingredientId', createdIngredient.id)
                                        setCreatingSubstitutionIngredient(null)
                                    }}
                                    onIngredientCategoryCreated={onIngredientCategoryCreated}
                                    onCancel={() => setCreatingSubstitutionIngredient(null)}
                                />
                            )}

                            <button
                                type="button"
                                className="remove-ingredient-button remove-substitution-button"
                                onClick={() =>
                                    updateField(
                                        'substitutions',
                                        ingredient.substitutions.filter((_, i) => i !== index)
                                    )
                                }
                            >
                                Remove
                            </button>
                        </div>
                    ))}

                    {hasInvalidSubstitution && (
                        <p className="form-error">
                            Select an existing ingredient for the substitution or create one.
                        </p>
                    )}

                    <button
                        type="button"
                        className="add-item-button"
                        onClick={() =>
                            updateField('substitutions', [
                                ...(ingredient.substitutions || []),
                                {
                                    name: '',
                                    ingredientId: null,
                                    quantity: null,
                                    unit: null,
                                    preparation: '',
                                    note: ''
                                }
                            ])
                        }
                    >
                        Add substitution
                    </button>
                </div>
            )}
        </div>
    )
}

export default IngredientEditor