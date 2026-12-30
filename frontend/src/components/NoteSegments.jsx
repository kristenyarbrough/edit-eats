import { shouldAddSpaceBeforeNoteSegment } from '../utils/noteFormatting'

function NoteSegments({ segments = []}) {
    return segments.map((segment, segmentIndex) => {
        let content = segment.text ?? ''

        if (segment.linkUrl) {
            content = (
                <a
                    href={segment.linkUrl}
                    target="_blank"
                    rel="noreferrer"
                >
                    {content}
                </a>
            )
        }

        if (segment.bold) {
            content = <strong>{content}</strong>
        }

        if (segment.italic) {
            content = <em>{content}</em>
        }

        return (
            <span key={segmentIndex}>
                {shouldAddSpaceBeforeNoteSegment(segment, segmentIndex) && ' '}
                {content}
            </span>
        )
    })
}

export default NoteSegments