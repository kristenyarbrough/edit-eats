function Dialog({ icon: Icon, title, children, actions }) {
    return (
        <div className="dialog-backdrop">
            <div
                className="dialog"
                role="dialog"
                aria-model="true"
            >
                <div className="dialog-heading">
                    {Icon && <Icon className="dialog-icon" size={24} />}
                    <h2>{title}</h2>
                </div>

                <div className="dialog-content">
                    {children}
                </div>

                <div className="dialog-actions">
                    {actions}
                </div>
            </div>
        </div>
    )
}

export default Dialog