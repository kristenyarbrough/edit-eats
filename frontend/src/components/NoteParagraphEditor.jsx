import { useRef } from 'react'
import { shouldAddSpaceBeforeNoteSegment } from '../utils/noteFormatting'
import { readNoteNode } from '../utils/noteSegmentUtils'
import NoteSegments from './NoteSegments'

function NoteParagraphEditor({
    segments,
    onChange,
    onFocus,
    shouldSkipBlurSave = () => false
}) {
    const editorRef = useRef(null)

    const handleBlur = () => {
        if (shouldSkipBlurSave()) return

        const updatedSegments = Array.from(
            editorRef.current.childNodes
        ).flatMap((node) => readNoteNode(node))

        onChange(updatedSegments)
    }

    return (
        <div
            ref={editorRef}
            className="note-paragraph-editor"
            contentEditable
            suppressContentEditableWarning
            onBlur={handleBlur}
            onFocus={() => onFocus(editorRef.current, onChange, segments)}
        >
            <NoteSegments segments={segments} />
        </div>
    )
}

export default NoteParagraphEditor