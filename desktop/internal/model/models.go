package model

type Goal struct {
	ID                  string  `json:"id"`
	Name                string  `json:"name"`
	TargetAmount        int64   `json:"targetAmount"`
	PlanAmount          int64   `json:"planAmount"`
	PlanFrequency       string  `json:"planFrequency"`
	ImageHash           *string `json:"imageHash"`
	PresetIcon          string  `json:"presetIcon"`
	PresetTint          string  `json:"presetTint"`
	CreatedAt           int64   `json:"createdAt"`
	UpdatedAt           int64   `json:"updatedAt"`
	DeletedAt           *int64  `json:"deletedAt"`
	CompletedAt         *int64  `json:"completedAt"`
	IsArchivedCompleted bool    `json:"isArchivedCompleted"`
}

type GoalWithStats struct {
	Goal                        Goal   `json:"goal"`
	CollectedAmount             int64  `json:"collectedAmount"`
	RemainingAmount             int64  `json:"remainingAmount"`
	ProgressPercent             int    `json:"progressPercent"`
	ProgressFraction            float64 `json:"progressFraction"`
	EstimatedLabel              string `json:"estimatedLabel"`
	EstimatedCompletionEpochDay *int64 `json:"estimatedCompletionEpochDay"`
	TransactionCount            int    `json:"transactionCount"`
	ActiveReminderCount         int    `json:"activeReminderCount"`
	HasLocalImage               bool   `json:"hasLocalImage"`
}

type SavingTransaction struct {
	ID           string `json:"id"`
	GoalID       string `json:"goalId"`
	Type         string `json:"type"`
	Amount       int64  `json:"amount"`
	Note         string `json:"note"`
	DateEpochDay int64  `json:"dateEpochDay"`
	CreatedAt    int64  `json:"createdAt"`
	UpdatedAt    int64  `json:"updatedAt"`
	DeletedAt    *int64 `json:"deletedAt"`
}

type ReminderItem struct {
	ID          string  `json:"id"`
	GoalID      *string `json:"goalId"`
	Title       string  `json:"title"`
	Message     string  `json:"message"`
	Hour        int     `json:"hour"`
	Minute      int     `json:"minute"`
	RepeatDays  []int   `json:"repeatDays"`
	IsEnabled   bool    `json:"isEnabled"`
	RequestCode int     `json:"requestCode"`
	CreatedAt   int64   `json:"createdAt"`
	UpdatedAt   int64   `json:"updatedAt"`
	DeletedAt   *int64  `json:"deletedAt"`
}

type SyncSnapshot struct {
	App           string              `json:"app,omitempty"`
	SchemaVersion int                 `json:"schemaVersion"`
	ExportedAt    int64               `json:"exportedAt,omitempty"`
	Goals         []Goal              `json:"goals"`
	Transactions  []SavingTransaction `json:"transactions"`
	Reminders     []ReminderItem      `json:"reminders"`
}

type AppSettings struct {
	ThemeMode      string `json:"themeMode"`
	SortField      string `json:"sortField"`
	SortDirection  string `json:"sortDirection"`
	DriveConnected bool   `json:"driveConnected"`
	LastSyncedAt   *int64 `json:"lastSyncedAt"`
	LastSyncedHash string `json:"lastSyncedHash"`
	LastRemoteHash string `json:"lastRemoteHash"`
	IsDirty        bool   `json:"isDirty"`
	DriveFileID    string `json:"driveFileId"`
	CustomClientID string `json:"customClientId,omitempty"`
	CustomSecret   string `json:"customClientSecret,omitempty"`
}
