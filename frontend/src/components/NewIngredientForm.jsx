import { useState } from 'react'
import { UNIT_OPTIONS } from '../constants/unitOptions'

function NewIngredientForm({
    initialName = '',
    initialUnit = '',
    availableIngredientCategories = [],
    onIngredientCreated,
    onIngredientCategoryCreated,
    onCancel
}) {
    const [name, setName] = useState(initialName)
    const [defaultUnit, setDefaultUnit] = useState(initialUnit)
    const [ingredientCategoryId, setIngredientCategoryId] = useState('')
    const [ingredientError, setIngredientError] = useState('')
    const [creatingCategory, setCreatingCategory] = useState(false)
    const [newCategoryName, setNewCategoryName] = useState('')
    const [categoryError, setCategoryError] = useState('')

    const createCategory = async () => {
       const categoryName = newCategoryName.trim()

       if (!categoryName) {
           setCategoryError('Please enter a category name.')
           return
       }

       const existingCategory = availableIngredientCategories.find(
           (category) =>
               category.name.trim().toLowerCase() === categoryName.toLowerCase()
       )

       if (existingCategory) {
           setCategoryError('A category with this name already exists.')
           return
       }

       try {
           const response = await fetch('/api/ingredient-categories', {
               method: 'POST',
               headers: {
                   'Content-Type': 'application/json'
               },
               body: JSON.stringify({ name: categoryName }),
           })

           if (!response.ok) {
               throw new Error(`Could not create category (${response.status}).`)
           }

           const createdCategory = await response.json()

           onIngredientCategoryCreated(createdCategory)
           setIngredientCategoryId(createdCategory.id)
           setNewCategoryName('')
           setCreatingCategory(false)
           setCategoryError('')
       } catch (error) {
           console.error('Failed to create category:', error)
           setCategoryError(error.message || 'Failed to create category.')
       }
    }

    const createIngredient = async () => {
        if (!name.trim()) {
            setIngredientError('Please enter an ingredient name.')
            return
        }

        if (!defaultUnit) {
            setIngredientError('Please select a default unit.')
            return
        }

        if (!ingredientCategoryId || ingredientCategoryId === 'new') {
            setIngredientError('Please select or create an ingredient category.')
            return
        }

        try {
            const response = await fetch('/api/ingredients', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    name: name.trim(),
                    defaultUnit,
                    ingredientCategoryId
                }),
            })

            if (!response.ok) {
                throw new Error(`Could not create ingredient (${response.status}).`)
            }

            const createdIngredient = await response.json()

            onIngredientCreated(createdIngredient)
        } catch (error) {
            console.error('Failed to create ingredient:', error)
            setIngredientError(error.message || 'Failed to create ingredient.')
        }
    }

    return (
        <div className="new-ingredient-form">
            <input
                type="text"
                className="new-ingredient-name"
                value={name}
                onChange={(event) => {
                    setName(event.target.value)
                    setIngredientError('')
                }}
                placeholder="Ingredient name"
            />

            {ingredientError && (
                <p className="form-error ingredient-error">{ingredientError}</p>
            )}

            <select
                className={!defaultUnit ? 'placeholder-selected' : ''}
                value={defaultUnit}
                onChange={(event) => {
                    setDefaultUnit(event.target.value)
                    setIngredientError('')
                }}
            >
                <option value="" disabled>Unit</option>

                {UNIT_OPTIONS.map((unit) => (
                    <option key={unit.value} value={unit.value}>
                        {unit.label}
                    </option>
                ))}
            </select>

            <select
                className={`ingredient-category-match-select ${
                    !ingredientCategoryId ? 'placeholder-selected' : ''
                }`}
                value={ingredientCategoryId}
                onChange={(event) => {
                    const value = event.target.value

                    if (value === 'new') {
                        setIngredientCategoryId('new')
                        setCreatingCategory(true)
                        setCategoryError('')
                        return
                    }

                    setCreatingCategory(false)
                    setIngredientCategoryId(value ? Number(value) : '')
                    setIngredientError('')
                }}
            >
                <option value="" disabled>Ingredient category</option>

                {availableIngredientCategories.map((category) => (
                    <option
                        key={category.id}
                        value={category.id}
                    >
                        {category.name}
                    </option>
                ))}

                <option value="new">+ Create new category</option>
            </select>

            {creatingCategory && (
                <div className="new-category-form">
                    <input
                        type="text"
                        value={newCategoryName}
                        onChange={(event) => {
                            setNewCategoryName(event.target.value)
                            setCategoryError('')
                        }}
                        placeholder="New category name"
                    />

                    {categoryError && (
                        <p className="form-error">{categoryError}</p>
                    )}

                    <div className="new-category-actions">
                        <button
                            type="button"
                            onClick={createCategory}
                        >
                            Create Category
                        </button>

                        <button
                            type="button"
                            onClick={() => {
                                setCreatingCategory(false)
                                setIngredientCategoryId('')
                            }}
                        >
                            Cancel
                        </button>
                    </div>
                </div>
            )}

            <button
                type="button"
                className="create-ingredient-button"
                onClick={createIngredient}
            >
                Create Ingredient
            </button>

            <button
                type="button"
                className="cancel-ingredient-button"
                onClick={onCancel}
            >
                Cancel
            </button>
        </div>
    )
}

export default NewIngredientForm