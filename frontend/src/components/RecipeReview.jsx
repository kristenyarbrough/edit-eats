    import { useEffect, useRef, useState } from 'react'
    import { MoveLeft, MoveUp, MoveDown, GripVertical, Save, Link as LinkIcon, Eraser } from 'lucide-react'
    import {
        updateNestedSection,
        removeNestedSection,
        addNestedSection
    } from '../utils/nestedSectionUtils'
    import { moveItem } from '../utils/reorderUtils'
    import { readNoteNode, createLinkNoteSegment } from '../utils/noteSegmentUtils'
    import { getNoteParagraphs } from '../utils/noteFormatting'
    import IngredientEditor from './IngredientEditor'
    import InstructionStepEditor from './InstructionStepEditor'
    import IngredientSection from './IngredientSection'
    import InstructionSection from './InstructionSection'
    import TimeEditor from './TimeEditor'
    import NoteParagraphEditor from './NoteParagraphEditor'
    import Dialog from './Dialog'

    function RecipeReview ({ recipe, onBack, onSave }) {
        const [editedRecipe, setEditedRecipe] = useState(recipe)
        const [availableCategories, setAvailableCategories] = useState([])
        const [creatingRecipeCategory, setCreatingRecipeCategory] = useState(false)
        const [newRecipeCategoryName, setNewRecipeCategoryName] = useState('')
        const [recipeCategoryError, setRecipeCategoryError] = useState('')
        const [availableIngredients, setAvailableIngredients] = useState([])
        const [availableIngredientCategories, setAvailableIngredientCategories] = useState([])
        const [validationErrors, setValidationErrors] = useState({})
        const [hasAttemptedSave, setHasAttemptedSave] = useState(false)
        const [draggedIngredientIndex, setDraggedIngredientIndex] = useState(null)
        const [dragOverIngredientIndex, setDragOverIngredientIndex] = useState(null)
        const [draggedSectionIngredient, setDraggedSectionIngredient] = useState(null)
        const [dragOverSectionIngredient, setDragOverSectionIngredient] = useState(null)
        const [draggedStepIndex, setDraggedStepIndex] = useState(null)
        const [dragOverStepIndex, setDragOverStepIndex] = useState(null)
        const [draggedSectionIndex, setDraggedSectionIndex] = useState(null)
        const [dragOverSectionIndex, setDragOverSectionIndex] = useState(null)
        const [draggedIngredientSection, setDraggedIngredientSection] = useState(null)
        const [dragOverIngredientSection, setDragOverIngredientSection] = useState(null)
        const [draggedNoteIndex, setDraggedNoteIndex] = useState(null)
        const [dragOverNoteIndex, setDragOverNoteIndex] = useState(null)
        const [showLinkDialog, setShowLinkDialog] = useState(false)
        const [linkUrl, setLinkUrl] = useState('')
        const [linkText, setLinkText] = useState('')
        const servingsRef = useRef(null)
        const difficultyRef = useRef(null)
        const ingredientsRef = useRef(null)
        const methodRef = useRef(null)
        const pendingValidationScrollRef = useRef(null)
        const activeNoteEditorRef = useRef(null)
        const activeNoteChangeRef = useRef(null)
        const savedSelectionRef = useRef(null)
        const isLinkDialogOpenRef = useRef(false)
        const activeNoteSegmentsRef = useRef(null)

        const matchIngredient = (ingredient, availableIngredients) => {
            const matchingIngredient = availableIngredients.find(
                (availableIngredient) =>
                    availableIngredient.name.trim().toLowerCase() ===
                    (ingredient.ingredientName ?? ingredient.name)?.trim().toLowerCase()
            )

            return matchingIngredient && !ingredient.ingredientId
                ? {
                    ...ingredient,
                    ingredientId: matchingIngredient.id
                }
                : ingredient
        }
        const matchSectionIngredients = (sections, availableIngredients) =>
            sections.map((section) => ({
                ...section,

                ingredients: (section.ingredients ?? []).map((ingredient) => ({
                    ...matchIngredient(ingredient, availableIngredients),

                    substitutions: (ingredient.substitutions ?? []).map((substitution) =>
                        matchIngredient(substitution, availableIngredients)
                    )
                })),

                sections: matchSectionIngredients(
                    section.sections ?? [],
                    availableIngredients
                )
            }))
        useEffect(() => {
            const loadData = async () => {
                try {
                    const [
                        categoryResponse,
                        ingredientResponse,
                        ingredientCategoryResponse
                    ] = await Promise.all([
                        fetch('/api/recipe-categories'),
                        fetch('/api/ingredients'),
                        fetch('/api/ingredient-categories')
                    ])

                    if (!categoryResponse.ok) {
                        throw new Error(`Failed to load recipe categories (${categoryResponse.status})`)
                    }

                    if (!ingredientResponse.ok) {
                        throw new Error(`Failed to load ingredients (${ingredientResponse.status})`)
                    }

                    if (!ingredientCategoryResponse.ok) {
                        throw new Error(`Failed to load ingredient categories (${ingredientCategoryResponse.status})`)
                    }

                    const categories = await categoryResponse.json()
                    const ingredients = await ingredientResponse.json()
                    const ingredientCategories = await ingredientCategoryResponse.json()

                    setAvailableCategories(categories)
                    setAvailableIngredients(ingredients)
                    setAvailableIngredientCategories(ingredientCategories)

                    setEditedRecipe((currentRecipe) => ({
                        ...currentRecipe,

                        ingredients: (currentRecipe.ingredients ?? []).map((ingredient) => ({
                            ...matchIngredient(ingredient, ingredients),

                            substitutions: (ingredient.substitutions ?? []).map((substitution) =>
                                matchIngredient(substitution, ingredients)
                            )
                        })),

                        ingredientSections: matchSectionIngredients(
                            currentRecipe.ingredientSections ?? [],
                            ingredients
                        )
                    }))
                } catch (error) {
                    console.error('Failed to load recipe review data:', error)
                }
            }

            loadData()
        }, [])
        const updateRecipeField = (field, value) => {
            setEditedRecipe((current) => {
                const updatedRecipe = {
                    ...current,
                    [field]: value,
                }

                if (field === 'prepMinutes' || field === 'cookMinutes' || field === 'passiveMinutes') {
                    const prep = field === 'prepMinutes'
                        ? value
                        : current.prepMinutes

                    const cook = field === 'cookMinutes'
                        ? value
                        : current.cookMinutes

                    const passive = field === 'passiveMinutes'
                        ? value
                        : current.passiveMinutes

                    updatedRecipe.totalMinutes =
                        (prep || 0) + (cook || 0) + (passive || 0)
                }

                console.log('Update recipe field:', field, value)

                return updatedRecipe
            })
        }
        const updateNoteSegment = (noteIndex, segmentIndex, value) => {
            setEditedRecipe((current) => ({
                ...current,
                notes: current.notes.map((note, currentNoteIndex) =>
                    currentNoteIndex === noteIndex
                        ? {
                            ...note,
                            content: note.content.map((segment, currentSegmentIndex) =>
                                currentSegmentIndex === segmentIndex
                                    ? { ...segment, text: value }
                                    : segment
                            )
                        }
                        : note
                )
            }))
        }
        const updateNoteParagraph = (noteIndex, paragraphIndex, updatedSegments) => {
            setEditedRecipe((current) => ({
                ...current,
                notes: current.notes.map((note, currentNoteIndex) => {
                    if (currentNoteIndex !== noteIndex) {
                        return note
                    }

                    const paragraphs = getNoteParagraphs(note.content)
                    paragraphs[paragraphIndex] = updatedSegments

                    return {
                        ...note,
                        content: paragraphs.flatMap((paragraph, index) => [
                            ...(index > 0
                                ? [{ text: '\n\n', bold: false, italic: false, linkUrl: null }]
                                : []),
                            ...paragraph
                        ])
                    }
                })
            }))
        }
        const handleNoteFormatting = (action) => {
            const editor = activeNoteEditorRef.current

            if (!editor) return

            if (action === 'link') {
                const selection = window.getSelection()

                if (selection && selection.rangeCount > 0) {
                    const range = selection.getRangeAt(0)

                    const selectionStart = range.cloneRange()
                    selectionStart.selectNodeContents(editor)
                    selectionStart.setEnd(range.startContainer, range.startOffset)

                    const start = selectionStart.toString().length
                    const end = start + range.toString().length

                    savedSelectionRef.current = { start, end }
                    setLinkText(range.toString())
                } else {
                    savedSelectionRef.current = null
                    setLinkText('')
                }

                setLinkUrl('')
                isLinkDialogOpenRef.current = true
                setShowLinkDialog(true)
                return
            }

            editor.focus()

            if (action === 'clear') {
                document.execCommand('removeFormat', false, null)
                document.execCommand('unlink', false, null)
                return
            }

            document.execCommand(action, false, null)
        }
        const applyNoteLink = () => {
            const editor = activeNoteEditorRef.current
            const updateParagraph = activeNoteChangeRef.current
            const url = linkUrl.trim()
            const text = linkText.trim()
            const selection = savedSelectionRef.current

            if (!editor || !updateParagraph || !url || !text || !selection) return

            const currentSegments = activeNoteSegmentsRef.current

            const updatedSegments = createLinkNoteSegment(
                currentSegments,
                selection.start,
                selection.end,
                text,
                url
            )

            updateParagraph(updatedSegments)

            savedSelectionRef.current = null
            isLinkDialogOpenRef.current = false
            setShowLinkDialog(false)
        }
        const updateNotes = (updatedNotes) => {
            setEditedRecipe((current) => ({
                ...current,
                notes: updatedNotes.map((note, index) => ({
                    ...note,
                    number: index + 1
                }))
            }))
        }
        const addNote = (noteIndex) => {
            const notes = editedRecipe.notes ?? []

            updateNotes([
                ...notes,
                {
                    content: [
                        {
                            text: '',
                            bold: false,
                            italic: false,
                            linkUrl: null
                        }
                    ]
                }
            ])

            updateNotes([
                ...notes.slice(0, noteIndex),
                newNote,
                ...notes.slice(noteIndex)
            ])
        }
        const removeNote = (noteIndex) => {
            const notes = editedRecipe.notes ?? []

            updateNotes(notes.filter((_, index) => index !== noteIndex))
        }
        const moveNote = (noteIndex, direction) => {
            const notes = [...(editedRecipe.notes ?? [])]
            const newIndex = noteIndex + direction

            if (newIndex < 0 || newIndex >= notes.length) {
                return
            }

            ;[notes[noteIndex], notes[newIndex]] = [
                notes[newIndex],
                notes[noteIndex]
            ]

            updateNotes(notes)
        }
        const handleNoteDragStart = (event, noteIndex) => {
            setDraggedNoteIndex(noteIndex)
            event.dataTransfer.effectAllowed = 'move'
        }
        const handleNoteDragOver = (event, noteIndex) => {
            event.preventDefault()
            setDragOverNoteIndex(noteIndex)
        }
        const handleNoteDrop = (event, targetIndex) => {
            event.preventDefault()

            if (draggedNoteIndex === null || draggedNoteIndex === targetIndex) {
                return
            }

            const notes = [...(editedRecipe.notes ?? [])]
            const [draggedNote] = notes.splice(draggedNoteIndex, 1)
            notes.splice(targetIndex, 0, draggedNote)

            updateNotes(notes)

            setDraggedNoteIndex(null)
            setDragOverNoteIndex(null)
        }
        const handleNoteDragEnd = () => {
            setDraggedNoteIndex(null)
            setDragOverNoteIndex(null)
        }
        const updateIngredient = (index, updatedIngredient) => {
            setHasAttemptedSave(false)
            setValidationErrors({})
            setEditedRecipe((current) => {
                const updatedRecipe = {
                    ...current,
                    ingredients: current.ingredients.map(
                        (ingredient, ingredientIndex) =>
                            ingredientIndex === index
                            ? updatedIngredient
                            : ingredient
                    ),
                }

                updateIngredientValidation(updatedRecipe)

                return updatedRecipe
            })
        }
        const removeIngredient = (index) => {
            setEditedRecipe((current) => {
                const updatedRecipe = {
                    ...current,
                    ingredients: current.ingredients.filter(
                        (_, ingredientIndex) => ingredientIndex !== index
                    ),
                }

                updateIngredientValidation(updatedRecipe)

                return updatedRecipe
            })
        }
        const addIngredient = () => {
            setEditedRecipe((current) => ({
                ...current,
                ingredients: [
                    ...current.ingredients,
                    {
                        quantity: null,
                        unit: null,
                        ingredientName: '',
                        preparation: null,
                        optional: false
                    }
                ]
            }))
        }
        const moveIngredient = (fromIndex, toIndex) => {
            setEditedRecipe((current) => ({
                ...current,
                ingredients: moveItem(
                    current.ingredients,
                    fromIndex,
                    toIndex
                )
            }))
        }
        const addStep = () => {
            setEditedRecipe((current) => ({
                ...current,
                steps: [
                    ...current.steps,
                    {
                        id: crypto.randomUUID(),
                        instruction: ''
                    }
                ]
            }))
        }
        const moveStep = (fromIndex, toIndex) => {
            setEditedRecipe((current) => ({
                ...current,
                steps: moveItem(
                    current.steps,
                    fromIndex,
                    toIndex
                )
            }))
        }
        const moveInstructionSection = (sectionPath, fromIndex, toIndex) => {
            setEditedRecipe((currentRecipe) => {
                if (sectionPath.length === 0) {
                    return {
                       ...currentRecipe,
                        instructionSections: moveItem(
                            currentRecipe.instructionSections,
                            fromIndex,
                            toIndex
                        )
                    }
                }

                return {
                    ...currentRecipe,
                    instructionSections: updateNestedSection(
                        currentRecipe.instructionSections,
                        sectionPath,
                        (section) => ({
                            ...section,
                            sections: moveItem(
                                section.sections,
                                fromIndex,
                                toIndex
                            )
                        })
                    )
                }
            })
        }
        const addIngredientSection = (sectionPath = null) => {
            const newSection = {
                name: 'New section',
                ingredients: [
                    {
                        quantity: null,
                        unit: null,
                        ingredientName: '',
                        preparation: null,
                        optional: false
                    }
                ],
                sections: []
            }

            setEditedRecipe((current) => {
                if (sectionPath === null) {
                    return {
                        ...current,
                        ingredientSections: [
                            ...current.ingredientSections,
                            newSection
                        ]
                    }
                }

                return {
                    ...current,
                    ingredientSections: addNestedSection(
                        current.ingredientSections,
                        sectionPath,
                        newSection
                    )
                }
            })
        }
        const updateSectionIngredient = (
            sectionPath,
            ingredientIndex,
            updatedIngredient
        ) => {
            setHasAttemptedSave(false)
            setValidationErrors({})
            setEditedRecipe((current) => {
                const updatedRecipe = {
                    ...current,
                    ingredientSections: updateNestedSection(
                        current.ingredientSections,
                        sectionPath,
                        (section) => ({
                            ...section,
                            ingredients: section.ingredients.map(
                                (ingredient, index) =>
                                    index === ingredientIndex
                                        ? updatedIngredient
                                        : ingredient
                            )
                        })
                    )
                }

                updateIngredientValidation(updatedRecipe)

                return updatedRecipe
            })
        }
        const removeSectionIngredient = (
            sectionPath,
            ingredientIndex
        ) => {
            setEditedRecipe((current) => {
                const updatedRecipe = {
                    ...current,
                    ingredientSections: updateNestedSection(
                        current.ingredientSections,
                        sectionPath,
                        (section) => ({
                            ...section,
                            ingredients: section.ingredients.filter(
                                (_, index) => index !== ingredientIndex
                            )
                        })
                    )
                }

                updateIngredientValidation(updatedRecipe)

                return updatedRecipe
            })
        }
        const moveSectionIngredient = (
            sectionPath,
            fromIndex,
            toIndex
        ) => {
            setEditedRecipe((current) => ({
                ...current,
                ingredientSections: updateNestedSection(
                    current.ingredientSections,
                    sectionPath,
                    (section) => ({
                        ...section,
                        ingredients: moveItem(
                            section.ingredients,
                            fromIndex,
                            toIndex
                        )
                    })
                )
            }))
        }
        const moveIngredientSection = (
            sectionPath,
            fromIndex,
            toIndex
        ) => {
            setEditedRecipe((current) => {
                if (sectionPath.length === 0) {
                    return {
                        ...current,
                        ingredientSections: moveItem(
                            current.ingredientSections,
                            fromIndex,
                            toIndex
                        )
                    }
                }

                return {
                    ...current,
                    ingredientSections: updateNestedSection(
                        current.ingredientSections,
                        sectionPath,
                        (section) => ({
                            ...section,
                            sections: moveItem(
                                section.sections,
                                fromIndex,
                                toIndex
                            )
                        })
                    )
                }
            })
        }
        const handleIngredientSectionDragStart = (sectionPath, index) => {
            setDraggedIngredientSection({
                parentPath: sectionPath,
                index
            })
            setDragOverIngredientSection(null)
        }
        const handleIngredientSectionDragOver = (sectionPath, index) => {
            setDragOverIngredientSection({
                parentPath: sectionPath,
                index
            })
        }
        const handleIngredientSectionDrop = (sectionPath, index) => {
            if (!draggedIngredientSection) {
                return
            }

            const draggedParentPath = draggedIngredientSection.parentPath
            const targetParentPath = sectionPath

            const sameParent =
                draggedParentPath.length === targetParentPath.length &&
                draggedParentPath.every(
                    (part, i) => part === targetParentPath[i]
                )

            if (sameParent) {
                moveIngredientSection(
                    targetParentPath,
                    draggedIngredientSection.index,
                    index
                )
            }

            setDraggedIngredientSection(null)
            setDragOverIngredientSection(null)
        }
        const handleIngredientSectionDragEnd = () => {
            setDraggedIngredientSection(null)
            setDragOverIngredientSection(null)
        }
        const handleSectionIngredientDragStart = (
            event,
            sectionPath,
            index
        ) => {
            const path = sectionPath.join('.')

            setDraggedSectionIngredient({
                sectionPath: path,
                index
            })

            event.dataTransfer.effectAllowed = 'move'
            event.dataTransfer.setData(
                'application/x-edit-eats-section-ingredient',
                JSON.stringify({ sectionPath: path, index })
            )
        }
        const handleSectionIngredientDragOver = (
            event,
            sectionPath,
            index
        ) => {
            if (
                !event.dataTransfer.types.includes(
                    'application/x-edit-eats-section-ingredient'
                )
            ) {
                return
            }
            event.preventDefault()
            event.dataTransfer.dropEffect = 'move'

            setDragOverSectionIngredient({
                sectionPath: sectionPath.join('.'),
                index
            })
        }
        const handleSectionIngredientDrop = (
            event,
            sectionPath,
            index
        ) => {
            event.preventDefault()

            const dragged = JSON.parse(
                event.dataTransfer.getData(
                    'application/x-edit-eats-section-ingredient'
                )
            )

            const targetPath = sectionPath.join('.')

            // Only reorder within the same section
            if (dragged.sectionPath === targetPath) {
                moveSectionIngredient(
                    sectionPath,
                    dragged.index,
                    index
                )
            }

            setDraggedSectionIngredient(null)
            setDragOverSectionIngredient(null)
        }
        const handleSectionIngredientDragEnd = () => {
            setDraggedSectionIngredient(null)
            setDragOverSectionIngredient(null)
        }
        const addSectionIngredient = (sectionPath) => {
            setEditedRecipe((current) => ({
                ...current,
                ingredientSections: updateNestedSection(
                    current.ingredientSections,
                    sectionPath,
                    (section) => ({
                        ...section,
                        ingredients: [
                            ...section.ingredients,
                            {
                                quantity: null,
                                unit: null,
                                ingredientName: '',
                                preparation: null,
                                optional: false
                            }
                        ]
                    })
                )
            }))
        }
        const addInstructionSection = (sectionPath = null) => {
            const newSection = {
                id: crypto.randomUUID(),
                name: 'New section',
                steps: [
                    {
                        id: crypto.randomUUID(),
                        instruction: ''
                    }
                ],
                sections: []
            }

            setEditedRecipe((current) => {
                if (sectionPath === null) {
                    return {
                        ...current,
                        instructionSections: [
                            ...current.instructionSections,
                            newSection
                        ]
                    }
                }

                return{
                    ...current,
                    instructionSections: addNestedSection(
                        current.instructionSections,
                        sectionPath,
                        newSection
                    )
                }
            })
        }
        const updateSectionStep = (
            sectionPath,
            stepIndex,
            updatedStep
        ) => {
            setEditedRecipe((current) => {
                const updatedRecipe = {
                    ...current,
                    instructionSections: updateNestedSection(
                        current.instructionSections,
                        sectionPath,
                        (section) => ({
                            ...section,
                            steps: section.steps.map(
                                (step, index) =>
                                    index === stepIndex
                                        ? updatedStep
                                        : step
                            )
                        })
                    )
                }

                if (!hasMissingInstructions(updatedRecipe)) {
                    setValidationErrors((currentErrors) => {
                        const {
                            instructions,
                            ...remainingErrors
                        } = currentErrors

                    return remainingErrors
                    })
                }

                return updatedRecipe
            })
        }
        const removeSectionStep = (
            sectionPath,
            stepIndex
        ) => {
            setEditedRecipe((current) => ({
                ...current,
                instructionSections: updateNestedSection(
                    current.instructionSections,
                    sectionPath,
                    (section) => ({
                        ...section,
                        steps: section.steps.filter(
                            (_, index) => index !== stepIndex
                        )
                    })
                )
            }))
        }
        const addSectionStep = (sectionPath) => {
            setEditedRecipe((current) => ({
                ...current,
                instructionSections: updateNestedSection(
                    current.instructionSections,
                    sectionPath,
                    (section) => ({
                        ...section,
                        steps: [
                            ...(section.steps ?? []),
                            {
                                id: crypto.randomUUID(),
                                instruction: ''
                            }
                        ]
                    })
                )
            }))
        }
        const moveSectionStep = (sectionPath, fromIndex, toIndex) => {
            setEditedRecipe((current) => ({
                ...current,
                instructionSections: updateNestedSection(
                    current.instructionSections,
                    sectionPath,
                    (section) => ({
                        ...section,
                        steps: moveItem(
                            section.steps,
                            fromIndex,
                            toIndex
                        )
                    })
                )
            }))
        }
        const removeSection = (sectionPath) => {
            setEditedRecipe((current) => ({
                ...current,
                ingredientSections: removeNestedSection(
                    current.ingredientSections,
                    sectionPath
                )
            }))
        }
        const updateSectionName = (
            sectionPath,
            name
        ) => {
            setEditedRecipe((current) => ({
                ...current,
                ingredientSections: updateNestedSection(
                    current.ingredientSections,
                    sectionPath,
                    (section) => ({
                        ...section,
                        name
                    })
                )
            }))
        }
        const updateInstructionSectionName = (
            sectionPath,
            name
        ) => {
            setEditedRecipe((current) => ({
                ...current,
                instructionSections: updateNestedSection(
                    current.instructionSections,
                    sectionPath,
                    (section) => ({
                        ...section,
                        name
                    })
                )
            }))
        }
        const toggleCategory = (categoryId) => {
            setEditedRecipe((current) => {
                const currentCategories = current.categories ?? []

                const isSelected = currentCategories.some(
                    (category) => category.recipeCategoryId === categoryId
                )

                return {
                    ...current,
                    categories: isSelected
                        ? currentCategories.filter(
                            (category) =>
                                category.recipeCategoryId !== categoryId
                        )
                        : [
                            ...currentCategories,
                            {
                                recipeCategoryId: categoryId
                            }
                        ]
                }
            })
        }
        const handleIngredientCreated = (createdIngredient) => {
            setAvailableIngredients((currentIngredients) => [
                ...currentIngredients,
                createdIngredient,
            ])
        }
        const handleIngredientCategoryCreated = (createdCategory) => {
            setAvailableIngredientCategories((currentCategories) => [
                ...currentCategories,
                createdCategory,
            ])
        }
        const removeInstructionSection = (sectionPath) => {
            setEditedRecipe((current) => ({
                ...current,
                instructionSections: removeNestedSection(
                    current.instructionSections,
                    sectionPath
                )
            }))
        }
        const buildIngredientSectionRequest = (section) => ({
            name: section.name,

            ingredients: section.ingredients.map((ingredient) => ({
                ingredientId: ingredient.ingredientId,
                quantity: ingredient.quantity,
                unit: ingredient.unit,
                alternativeQuantity: ingredient.alternativeQuantity,
                alternativeUnit: ingredient.alternativeUnit,
                preparation: ingredient.preparation,
                note: ingredient.note,
                optional: ingredient.optional,

                substitutions: (ingredient.substitutions ?? []).map((substitution) => ({
                    ingredientId: substitution.ingredientId,
                    name: substitution.name ?? substitution.ingredientName,
                    quantity: substitution.quantity,
                    unit: substitution.unit,
                    preparation: substitution.preparation,
                    note: substitution.note
                }))
            })),

            sections: section.sections.map(buildIngredientSectionRequest),
        })
        const buildInstructionSectionRequest = (section) => ({
            name: section.name,

            steps: section.steps.map((step) => ({
                instruction: step.instruction
            })),

            sections: section.sections.map(buildInstructionSectionRequest),
        })
        const hasEmptyIngredients = (recipe) => {
            const hasInvalidIngredient = (ingredients = []) =>
                ingredients.some(
                    (ingredient) =>
                        !ingredient.ingredientId
                )

            const hasInvalidIngredientInSections = (sections = []) =>
                sections.some(
                    (section) =>
                        hasInvalidIngredient(section.ingredients) ||
                        hasInvalidIngredientInSections(section.sections)
                )

            return (
                hasInvalidIngredient(recipe.ingredients) ||
                hasInvalidIngredientInSections(recipe.ingredientSections)
            )
        }
        const hasEmptySubstitutions = (recipe) => {
            const hasInvalidSubstitution = (ingredients = []) =>
                ingredients.some((ingredient) =>
                    (ingredient.substitutions ?? []).some(
                        (substitution) => !(substitution.name ?? substitution.ingredientName)?.trim() ||
                        !substitution.ingredientId
                    )
                )

            const hasInvalidSubstitutionInSections = (sections = []) =>
                sections.some(
                    (section) =>
                        hasInvalidSubstitution(section.ingredients) ||
                        hasInvalidSubstitutionInSections(section.sections)
                )

            return (
                hasInvalidSubstitution(recipe.ingredients) ||
                hasInvalidSubstitutionInSections(recipe.ingredientSections)
            )
        }
        const hasMissingInstructions = (recipe) => {
            const hasEmptyStep = (steps = []) =>
                steps.some((step) => !step.instruction?.trim())

            const hasEmptyInstructionInSections = (sections = []) =>
                sections.some(
                    (section) =>
                        hasEmptyStep(section.steps) ||
                        hasEmptyInstructionInSections(section.sections)
                )

            const hasNoInstructions =
                (recipe.steps ?? []).every(
                    (step) => !step.instruction?.trim()
                ) &&
                !(recipe.instructionSections ?? []).some(
                    (section) =>
                        (section.steps ?? []).some(
                            (step) => step.instruction?.trim()
                        ) ||
                        hasInstructionsInNestedSections(section.sections)
                )

            return (
                hasNoInstructions ||
                hasEmptyStep(recipe.steps) ||
                hasEmptyInstructionInSections(recipe.instructionSections)
            )
        }
        const hasInstructionsInNestedSections = (sections = []) =>
            sections.some(
                (section) =>
                    (section.steps ?? []).some(
                        (step) => step.instruction?.trim()
                    ) ||
                    hasInstructionsInNestedSections(section.sections)
            )
        const updateIngredientValidation = (updatedRecipe) => {
            if (!hasEmptyIngredients(updatedRecipe)) {
                setValidationErrors((currentErrors) => {
                    const { ingredients, ...remainingErrors } = currentErrors
                    return remainingErrors
                })
            }
        }
        const validateRecipe = () => {
            const errors = {}

            if (!editedRecipe.difficulty) {
                errors.difficulty = 'Please select a difficulty'
            }

            if (
                editedRecipe.servings === '' ||
                editedRecipe.servings == null ||
                Number(editedRecipe.servings) < 1
            ) {
                errors.servings = 'Please enter at least 1 serving.'
            }

            if (hasEmptyIngredients(editedRecipe)) {
                errors.ingredients = 'Please select or create an ingredient.'
            }

            if (hasEmptySubstitutions(editedRecipe)) {
                errors.substitutions = 'Select an existing ingredient for the substitution or create one.'
            }

            if (hasMissingInstructions(editedRecipe)) {
                errors.instructions = 'Please complete or remove empty steps.'}

            pendingValidationScrollRef.current =
                errors.servings ? servingsRef :
                errors.difficulty ? difficultyRef :
                errors.ingredients || errors.substitutions ? ingredientsRef :
                errors.instructions ? methodRef :
                null

            setValidationErrors(errors)

            if (Object.keys(errors).length > 0) {
                return false
            }

            return true
        }

        const buildSaveRequest =() => {
            return {
                id: editedRecipe.id,
                name: editedRecipe.name,
                prepMinutes: editedRecipe.prepMinutes,
                cookMinutes: editedRecipe.cookMinutes,
                passiveMinutes: editedRecipe.passiveMinutes,
                servings: editedRecipe.servings,
                difficulty: editedRecipe.difficulty,
                sourceUrl: editedRecipe.sourceUrl,
                imageUrl: editedRecipe.imageUrl,
                storageInstructions: editedRecipe.storageInstructions,
                freezerInstructions: editedRecipe.freezerInstructions,

                notes: (editedRecipe.notes ?? []).map((note) => ({
                    number: note.number,
                    content: (note.content ?? []).map((segment) => ({
                        text: segment.text,
                        bold: segment.bold,
                        italic: segment.italic,
                        linkUrl: segment.linkUrl
                    }))
                })),

                ingredients: (editedRecipe.ingredients ?? []).map((ingredient) => ({
                    ingredientId: ingredient.ingredientId,
                    quantity: ingredient.quantity,
                    unit: ingredient.unit,
                    alternativeQuantity: ingredient.alternativeQuantity,
                    alternativeUnit: ingredient.alternativeUnit,
                    preparation: ingredient.preparation,
                    note: ingredient.note,
                    optional: ingredient.optional,

                    substitutions: (ingredient.substitutions ?? []).map((substitution) => ({
                        ingredientId: substitution.ingredientId,
                        name: substitution.name ?? substitution.ingredientName,
                        quantity: substitution.quantity,
                        unit: substitution.unit,
                        preparation: substitution.preparation,
                        note: substitution.note
                    }))
                })),

                steps: (editedRecipe.steps ?? []).map((step) => ({
                    instruction: step.instruction
                })),

                ingredientSections: (editedRecipe.ingredientSections ?? []).map(
                    buildIngredientSectionRequest
                ),
                instructionSections: (editedRecipe.instructionSections ?? []).map(
                    buildInstructionSectionRequest
                ),
                categories: (editedRecipe.categories ?? []).map((category) => ({
                    recipeCategoryId: category.id
                }))
            }
        }
        useEffect(() => {
            const targetRef = pendingValidationScrollRef.current

            if (!targetRef?.current) {
                return
            }

            targetRef.current.scrollIntoView({
                behavior: 'smooth',
                block: 'center'
            })

            if (targetRef === servingsRef || targetRef === difficultyRef) {
                targetRef.current.focus()
            }

            pendingValidationScrollRef.current = null
        }, [validationErrors])

        return (
            <div className="recipe-review">
                <div className="recipe-card">
                    <div className="recipe-header">
                        <p className="recipe-review-label">Review Recipe</p>

                        <input
                            className="recipe-name-input"
                            type="text"
                            value={editedRecipe.name}
                            onChange={(event) =>
                                updateRecipeField('name', event.target.value)
                            }
                        />

                        <div className="recipe-meta">
                            <div className="recipe-meta-field-wrapper">
                                <label className="recipe-meta-field">
                                    Serves:
                                    <input
                                        ref={servingsRef}
                                        type="number"
                                        min="1"
                                        value={editedRecipe.servings ?? ''}
                                        onChange={(event) => {
                                            const value = event.target.value === ''
                                                ? ''
                                                : Number(event.target.value)

                                            updateRecipeField('servings', value)

                                            if (value !== '' && Number(value) >= 1) {
                                                setValidationErrors((currentErrors) => {
                                                    const { servings, ...remainingErrors } = currentErrors
                                                    return remainingErrors
                                                })
                                            }
                                        }}
                                    />
                                    people
                                </label>

                                {validationErrors.servings && (
                                    <p className="form-error">
                                        {validationErrors.servings}
                                    </p>
                                )}
                            </div>

                            <div className="recipe-meta-field-wrapper">
                                <label className="recipe-meta-field">
                                    Difficulty:
                                    <select
                                        ref={difficultyRef}
                                        className={!editedRecipe.difficulty ? 'placeholder-selected' : ''}
                                        value={editedRecipe.difficulty ?? ''}
                                        onChange={(event) => {
                                            const value = event.target.value || null

                                            updateRecipeField('difficulty', value)

                                            if (value) {
                                                setValidationErrors((currentErrors) => {
                                                    const { difficulty, ...remainingErrors } = currentErrors
                                                    return remainingErrors
                                                })
                                            }
                                        }}
                                    >
                                        <option value="" disabled>Select difficulty</option>
                                        <option value="EASY">Easy</option>
                                        <option value="MEDIUM">Medium</option>
                                        <option value="HARD">Hard</option>
                                        <option value="EXPERT">Expert</option>
                                    </select>
                                </label>

                                {validationErrors.difficulty && (
                                    <p className="form-error">
                                        {validationErrors.difficulty}
                                    </p>
                                )}
                            </div>

                            <TimeEditor
                                label="Prep:"
                                value={editedRecipe.prepMinutes}
                                onChange={(value) =>
                                    updateRecipeField('prepMinutes', value)
                                }
                            />

                            <TimeEditor
                                label="Cook:"
                                value={editedRecipe.cookMinutes}
                                onChange={(value) =>
                                    updateRecipeField('cookMinutes', value)
                                }
                            />

                            <TimeEditor
                                label="Inactive:"
                                value={editedRecipe.passiveMinutes}
                                onChange={(value) =>
                                    updateRecipeField('passiveMinutes', value)
                                }
                            />

                            <TimeEditor
                                label="Total:"
                                value={editedRecipe.totalMinutes}
                                onChange={(value) =>
                                    updateRecipeField('totalMinutes', value)
                                }
                            />
                        </div>
                    </div>

                    <section className="recipe-section">
                        <h2>Recipe Image & Source</h2>

                        <div className="recipe-meta-field-wrapper">
                            <label className="recipe-meta-field">
                                Image URL:
                                <input
                                    type="url"
                                    value={editedRecipe.imageUrl ?? ''}
                                    onChange={(event) =>
                                        updateRecipeField('imageUrl', event.target.value)
                                    }
                                    placeholder="https://example.com/recipe-image.jpg"
                                />
                            </label>
                            {editedRecipe.imageUrl && (
                                <img
                                    className="recipe-review-image-preview"
                                    src={editedRecipe.imageUrl}
                                    alt={`Preview of ${editedRecipe.name}`}
                                />
                            )}
                        </div>

                        <div className="recipe-meta-field-wrapper">
                            <label className="recipe-meta-field">
                                Source URL:
                                <input
                                    type="url"
                                    value={editedRecipe.sourceUrl ?? ''}
                                    onChange={(event) =>
                                        updateRecipeField('sourceUrl', event.target.value)
                                    }
                                    placeholder="https://example.com/original-recipe"
                                />
                            </label>
                        </div>
                    </section>

                    <section className="recipe-section">
                        <h2>Categories</h2>

                        <button
                            type="button"
                            className={`add-item-button ${creatingRecipeCategory ? 'cancel-category-button' : ''}`}
                            onClick={() => setCreatingRecipeCategory((current) => !current)}
                        >
                            {creatingRecipeCategory ? 'Cancel' : 'Add category'}
                        </button>

                        {creatingRecipeCategory && (
                            <div className="new-category-form">
                                <input
                                    type="text"
                                    value={newRecipeCategoryName}
                                    onChange={(event) =>
                                        setNewRecipeCategoryName(event.target.value)
                                    }
                                    placeholder="New recipe category name"
                                />

                                <button
                                    type="button"
                                    onClick={async () => {
                                        const name = newRecipeCategoryName.trim()

                                        if (!name) {
                                            setRecipeCategoryError('Please enter a category name.')
                                            return
                                        }

                                        setRecipeCategoryError('')

                                        try {
                                            const response = await fetch(
                                                `/api/recipe-categories?name=${encodeURIComponent(name)}`,
                                                {
                                                    method: 'POST'
                                                }
                                            )

                                            if (!response.ok) {
                                                const message = await response.text()
                                                throw new Error(message || 'Failed to create category.')
                                            }

                                            const createdCategory = await response.json()

                                            setAvailableCategories((current) =>
                                                [...current, createdCategory].sort((a, b) =>
                                                    a.name.localeCompare(b.name)
                                                )
                                            )

                                            setEditedRecipe((current) => ({
                                                ...current,
                                                categories: [
                                                    ...(current.categories ?? []),
                                                    { recipeCategoryId: createdCategory.id }
                                                ]
                                            }))

                                            setNewRecipeCategoryName('')
                                            setCreatingRecipeCategory(false)
                                        } catch (error) {
                                            setRecipeCategoryError(error.message)
                                        }
                                    }}
                                >
                                    Create category
                                </button>
                            </div>
                        )}

                        <div className="category-list">
                            {availableCategories.map((category) => {
                                const isSelected = (editedRecipe.categories ?? []).some(
                                    (selectedCategory) =>
                                        selectedCategory.recipeCategoryId === category.id
                                )

                                return (
                                    <label key={category.id} className="category-option">
                                        <input
                                            type="checkbox"
                                            checked={isSelected}
                                            onChange={() => toggleCategory(category.id)}
                                        />

                                        {category.name}
                                    </label>
                                )
                            })}
                        </div>
                    </section>

                    <section className="recipe-section" ref={ingredientsRef}>
                        <h2>Ingredients</h2>

                        {validationErrors.ingredients && (
                            <p className="form-error">
                                {validationErrors.ingredients}
                            </p>
                        )}

                        <div className="recipe-section-actions">
                            <button
                                type="button"
                                className="add-item-button"
                                onClick={addIngredient}
                            >
                                Add ingredient
                            </button>

                            <button
                                type="button"
                                className="add-item-button"
                                onClick={() => addIngredientSection()}
                            >
                                Add section
                            </button>
                        </div>

                        <div className="ingredient-list">
                            {editedRecipe.ingredients.map((ingredient, index) => (
                                <IngredientEditor
                                    key={index}
                                    ingredient={ingredient}
                                    showValidationErrors={hasAttemptedSave}
                                    availableIngredients={availableIngredients}
                                    availableIngredientCategories={availableIngredientCategories}
                                    onIngredientCreated={handleIngredientCreated}
                                    onIngredientCategoryCreated={handleIngredientCategoryCreated}
                                    onChange={(updatedIngredient) =>
                                        updateIngredient(
                                            index,
                                            updatedIngredient
                                        )
                                    }
                                    onRemove={() => removeIngredient(index)}
                                    onMoveUp={() => moveIngredient(index, index - 1)}
                                    onMoveDown={() => moveIngredient(index, index + 1)}
                                    canMoveUp={index > 0}
                                    canMoveDown={index < editedRecipe.ingredients.length - 1}
                                    onDragStart={(event) => {
                                        setDraggedIngredientIndex(index)

                                        event.dataTransfer.effectAllowed = 'move'
                                        event.dataTransfer.setData(
                                            'application/x-edit-eats-ingredient',
                                            index.toString()
                                        )
                                    }}

                                    onDragOver={(event) => {
                                        if (
                                            !event.dataTransfer.types.includes(
                                                'application/x-edit-eats-ingredient'
                                            )
                                        ) {
                                            return
                                        }

                                        event.preventDefault()
                                        setDragOverIngredientIndex(index)
                                        event.dataTransfer.dropEffect = 'move'
                                    }}

                                    onDrop={(event) => {
                                        event.preventDefault()

                                        const draggedIndex = Number(
                                            event.dataTransfer.getData(
                                                'application/x-edit-eats-ingredient'
                                            )
                                        )

                                        moveIngredient(draggedIndex, index)

                                        setDraggedIngredientIndex(null)
                                        setDragOverIngredientIndex(null)
                                    }}

                                    onDragEnd={() => {
                                        setDraggedIngredientIndex(null)
                                        setDragOverIngredientIndex(null)
                                    }}

                                    isDragging={draggedIngredientIndex === index}
                                    isDragOver={
                                        dragOverIngredientIndex === index &&
                                        draggedIngredientIndex !== index
                                    }
                                />
                            ))}
                        </div>

                        {editedRecipe.ingredientSections.map((section, index) => (
                            <IngredientSection
                                key={index}
                                section={section}
                                sectionPath={[index]}
                                showValidationErrors={hasAttemptedSave}
                                availableIngredients={availableIngredients}
                                availableIngredientCategories={availableIngredientCategories}
                                onIngredientCreated={handleIngredientCreated}
                                onIngredientCategoryCreated={handleIngredientCategoryCreated}
                                onUpdateIngredient={updateSectionIngredient}
                                onRemoveIngredient={removeSectionIngredient}
                                onMoveIngredient={moveSectionIngredient}
                                onDragStartIngredient={handleSectionIngredientDragStart}
                                onDragOverIngredient={handleSectionIngredientDragOver}
                                onDropIngredient={handleSectionIngredientDrop}
                                onDragEndIngredient={handleSectionIngredientDragEnd}
                                draggedIngredient={draggedSectionIngredient}
                                dragOverIngredient={dragOverSectionIngredient}
                                onDragStartSection={handleIngredientSectionDragStart}
                                onDragOverSection={handleIngredientSectionDragOver}
                                onDropSection={handleIngredientSectionDrop}
                                onDragEndSection={handleIngredientSectionDragEnd}
                                draggedIngredientSection={draggedIngredientSection}
                                dragOverIngredientSection={dragOverIngredientSection}
                                onRemoveSection={removeSection}
                                onUpdateSectionName={updateSectionName}
                                onAddIngredient={addSectionIngredient}
                                onAddSection={addIngredientSection}
                                sectionIndex={index}
                                sectionCount={editedRecipe.ingredientSections.length}
                                onMoveSection={moveIngredientSection}
                            />
                        ))}
                    </section>

                    <section className="recipe-section" ref={methodRef}>
                        <h2>Method</h2>

                        {validationErrors.instructions && (
                            <p className="form-error">
                                {validationErrors.instructions}
                            </p>
                        )}

                        <div className="instruction-actions">
                            <button
                                type="button"
                                className="add-item-button"
                                onClick={addStep}
                            >
                                Add step
                            </button>

                            <button
                                type="button"
                                className="add-item-button"
                                onClick={() => addInstructionSection()}
                            >
                                Add section
                            </button>
                        </div>

                        <div className="instruction-list">
                            {editedRecipe.steps.map((step, index) => (
                                <InstructionStepEditor
                                    key={step.id}
                                    step={step}
                                    stepNumber={index + 1}
                                    onChange={(updatedStep) => {
                                        setEditedRecipe((current) => {
                                            const updatedRecipe = {
                                                ...current,
                                                steps: current.steps.map(
                                                    (currentStep, stepIndex) =>
                                                        stepIndex === index
                                                            ? updatedStep
                                                            : currentStep
                                                )
                                            }

                                            if (!hasMissingInstructions(updatedRecipe)) {
                                                setValidationErrors((currentErrors) => {
                                                    const {
                                                        instructions,
                                                        ...remainingErrors
                                                    } = currentErrors

                                                    return remainingErrors
                                                })
                                            }

                                            return updatedRecipe
                                        })
                                    }}

                                    onRemove={() =>
                                        setEditedRecipe((current) => ({
                                            ...current,
                                            steps: current.steps.filter(
                                                (_, stepIndex) =>
                                                    stepIndex !== index
                                            )
                                        }))
                                    }

                                    onMoveUp={() => moveStep(index, index - 1)}

                                    onMoveDown={() => moveStep(index, index + 1)}

                                    canMoveUp={index > 0}

                                    canMoveDown={index < editedRecipe.steps.length - 1}

                                    onDragStart={(event) => {
                                        setDraggedStepIndex(index)

                                        event.dataTransfer.effectAllowed = 'move'
                                        event.dataTransfer.setData(
                                            'application/x-edit-eats-step',
                                            index.toString()
                                        )
                                    }}

                                    onDragOver={(event) => {
                                        if (
                                            !event.dataTransfer.types.includes(
                                                'application/x-edit-eats-step'
                                            )
                                        ) {
                                            return
                                        }

                                        event.preventDefault()
                                        setDragOverStepIndex(index)

                                        event.dataTransfer.dropEffect = 'move'
                                    }}

                                    onDrop={(event) => {
                                        event.preventDefault()

                                        const draggedIndex = Number(
                                            event.dataTransfer.getData('application/x-edit-eats-step')
                                        )

                                        moveStep(
                                            draggedIndex,
                                            index
                                        )

                                        setDraggedStepIndex(null)
                                        setDragOverStepIndex(null)
                                    }}

                                    onDragEnd={() => {
                                        setDraggedStepIndex(null)
                                        setDragOverStepIndex(null)
                                    }}

                                    isDragging={draggedStepIndex === index}
                                    isDragOver={
                                        dragOverStepIndex === index &&
                                        draggedStepIndex !== index
                                    }
                                />
                            ))}
                        </div>

                        {editedRecipe.instructionSections.map((section, index) => (
                            <InstructionSection
                                key={section.id}
                                section={section}
                                sectionPath={[index]}
                                sectionIndex={index}
                                sectionCount={editedRecipe.instructionSections.length}
                                onUpdateStep={updateSectionStep}
                                onRemoveStep={removeSectionStep}
                                onRemoveSection={removeInstructionSection}
                                onUpdateSectionName={updateInstructionSectionName}
                                onAddStep={addSectionStep}
                                onAddSection={addInstructionSection}
                                onMoveStep={moveSectionStep}
                                onMoveSection={moveInstructionSection}

                                onDragStart={() => {
                                    setDraggedSectionIndex(index)
                                }}

                                onDragOver={() => {
                                    setDragOverSectionIndex(index)
                                }}

                                onDrop={(draggedIndex) => {
                                    if (draggedIndex !== null) {
                                        moveInstructionSection(
                                            [],
                                            draggedSectionIndex,
                                            index
                                        )
                                    }

                                    setDraggedSectionIndex(null)
                                    setDragOverSectionIndex(null)
                                }}

                                onDragEnd={() => {
                                    setDraggedSectionIndex(null)
                                    setDragOverSectionIndex(null)
                                }}

                                isDragging={draggedSectionIndex === index}

                                isDragOver={
                                    dragOverSectionIndex === index &&
                                    draggedSectionIndex !== index
                                }
                            />
                        ))}
                    </section>

                    <section className="recipe-section">
                        <h2>Notes</h2>

                        <button
                            type="button"
                            className="add-item-button"
                            onClick={addNote}
                        >
                            Add note
                        </button>

                        {(editedRecipe.notes ?? []).map((note, noteIndex) => (
                            <div
                                key={noteIndex}
                                className={`recipe-note-row ${
                                    draggedNoteIndex === noteIndex ? 'dragging' : ''
                                } ${
                                    dragOverNoteIndex === noteIndex ? 'drag-over' : ''
                                }`}
                                onDragOver={(event) => handleNoteDragOver(event, noteIndex)}
                                onDrop={(event) => handleNoteDrop(event, noteIndex)}
                            >
                                <span
                                    className="drag-handle"
                                    draggable="true"
                                    onDragStart={(event) =>
                                        handleNoteDragStart(event, noteIndex)
                                    }
                                    onDragEnd={handleNoteDragEnd}
                                >
                                    <GripVertical size={16} />
                                </span>

                                <div className="recipe-note-content">
                                    <h3>Note {note.number ?? noteIndex + 1}</h3>

                                    <div className="note-text-container">
                                        <div className="note-formatting-toolbar">
                                            <button
                                                type="button"
                                                onMouseDown={(event) => event.preventDefault()}
                                                onClick={() => handleNoteFormatting('bold')}
                                                aria-label="Bold"
                                                title="Bold"
                                            >
                                                <strong>B</strong>
                                            </button>

                                            <button
                                                type="button"
                                                onMouseDown={(event) => event.preventDefault()}
                                                onClick={() => handleNoteFormatting('italic')}
                                                aria-label="Italic"
                                                title="Italic"
                                            >
                                                <em>I</em>
                                            </button>

                                            <button
                                                type="button"
                                                onMouseDown={(event) => event.preventDefault()}
                                                onClick={() => handleNoteFormatting('link')}
                                                aria-label="Insert link"
                                                title="Insert link"
                                            >
                                                <LinkIcon size={14} />
                                            </button>

                                            <button
                                                type="button"
                                                onMouseDown={(event) => event.preventDefault()}
                                                onClick={() => handleNoteFormatting('clear')}
                                                aria-label="Clear formatting"
                                                title="Clear formatting"
                                            >
                                                <Eraser size={14} />
                                            </button>
                                        </div>
                                        {getNoteParagraphs(note.content).map((paragraph, paragraphIndex) => (
                                            <NoteParagraphEditor
                                                key={`${paragraphIndex}-${JSON.stringify(paragraph)}`}
                                                segments={paragraph}
                                                onChange={(updatedSegments) =>
                                                    updateNoteParagraph(
                                                        noteIndex,
                                                        paragraphIndex,
                                                        updatedSegments
                                                    )
                                                }
                                                onFocus={(editor, onChange, segments) => {
                                                    activeNoteEditorRef.current = editor
                                                    activeNoteChangeRef.current = onChange
                                                    activeNoteSegmentsRef.current = segments
                                                }}
                                            />
                                        ))}
                                    </div>
                                </div>

                                <div className="note-editor-actions">
                                    <button
                                        type="button"
                                        className="move-ingredient-button"
                                        onClick={() => moveNote(noteIndex, -1)}
                                        disabled={noteIndex === 0}
                                        aria-label="Move note up"
                                    >
                                        <MoveUp size={14} />
                                    </button>

                                    <button
                                        type="button"
                                        className="move-ingredient-button"
                                        onClick={() => moveNote(noteIndex, 1)}
                                        disabled={noteIndex === (editedRecipe.notes ?? []).length - 1}
                                        aria-label="Move note down"
                                    >
                                        <MoveDown size={14} />
                                    </button>

                                    <button
                                        type="button"
                                        className="remove-ingredient-button"
                                        onClick={() => removeNote(noteIndex)}
                                    >
                                        Remove
                                    </button>

                                </div>
                            </div>
                        ))}

                    </section>

                    <section className="recipe-section">
                        <h2>Storage & Freezing</h2>

                        <div className="recipe-meta-field-wrapper">
                            <label>
                                Storage Instructions:
                                <div className="textarea-wrapper">
                                    <textarea
                                        value={editedRecipe.storageInstructions ?? ''}
                                        onChange={(event) =>
                                            updateRecipeField('storageInstructions', event.target.value)
                                        }
                                        placeholder="Are there any storage instructions?"
                                        rows={3}
                                    />
                                </div>
                            </label>
                        </div>

                        <div className="recipe-meta-field-wrapper">
                            <label>
                                Freezer Instructions:
                                <div className="textarea-wrapper">
                                    <textarea
                                        value={editedRecipe.freezerInstructions ?? ''}
                                        onChange={(event) =>
                                            updateRecipeField('freezerInstructions', event.target.value)
                                        }
                                        placeholder="Are there any instructions for freezing and thawing?"
                                        rows={3}
                                    />
                                </div>
                            </label>
                        </div>
                    </section>

                    <div className="recipe-review-actions">
                        <button
                            type="button"
                            className="button-secondary"
                            onClick={onBack}>
                            <MoveLeft size={20} strokeWidth={1.8} />
                            Back
                        </button>

                        <button
                            type="button"
                            className="button-primary"
                            onClick={() => {
                                setHasAttemptedSave(true)

                                if (validateRecipe()) {
                                    console.log('Recipe update payload:', JSON.stringify(buildSaveRequest(), null, 2))
                                    onSave(buildSaveRequest())
                                }
                            }}
                        >
                            <Save size={20} strokeWidth={1.8} />
                            Save Recipe
                        </button>
                    </div>
                </div>
                {showLinkDialog && (
                    <Dialog
                        icon={LinkIcon}
                        title="Insert link"
                        actions={
                            <>
                                <button
                                    type="button"
                                    className="delete-dialog-cancel"
                                    onClick={() => {
                                        isLinkDialogOpenRef.current = false
                                        savedSelectionRef.current = null
                                        setShowLinkDialog(false)
                                        activeNoteEditorRef.current?.focus()
                                    }}
                                >
                                    Cancel
                                </button>

                                <button
                                    type="button"
                                    className="button-primary"
                                    onClick={applyNoteLink}
                                    disabled={!linkUrl.trim()}
                                >
                                    Insert link
                                </button>
                            </>
                        }
                    >
                        <label className="recipe-meta-field">
                            Display text
                            <input
                                type="text"
                                value={linkText}
                                onChange={(event) => setLinkText(event.target.value)}
                                placeholder="Text to display"
                                autofocus
                            />
                        </label>
                        <label className="recipe-meta-field">
                            Link URL
                            <input
                                type="url"
                                value={linkUrl}
                                onChange={(event) => setLinkUrl(event.target.value)}
                                placeholder="https://example.com"
                            />
                        </label>
                    </Dialog>
                )}
            </div>
        )
    }

    export default RecipeReview