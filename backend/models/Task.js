const mongoose = require('mongoose');

const PRIORITIES = ['High', 'Medium', 'Low'];
const STATUSES = ['Pending', 'Completed'];

const taskSchema = new mongoose.Schema(
  {
    userId: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      required: [true, 'Task owner userId is required'],
      index: true,
    },
    title: {
      type: String,
      required: [true, 'Task title is required'],
      trim: true,
      minlength: [1, 'Task title cannot be empty'],
      maxlength: [120, 'Task title cannot exceed 120 characters'],
    },
    description: {
      type: String,
      trim: true,
      maxlength: [1000, 'Description cannot exceed 1000 characters'],
      default: '',
    },
    priority: {
      type: String,
      enum: {
        values: PRIORITIES,
        message: 'Priority must be High, Medium, or Low',
      },
      required: [true, 'Priority is required'],
      default: 'Medium',
    },
    dueDate: {
      type: String,
      required: [true, 'Due date is required'],
      match: [/^\d{4}-\d{2}-\d{2}$/, 'Due date must be in YYYY-MM-DD format'],
    },
    dueTime: {
      type: String,
      required: [true, 'Due time is required'],
      match: [/^([01]\d|2[0-3]):[0-5]\d$/, 'Due time must be in HH:mm (24-hour) format'],
    },
    status: {
      type: String,
      enum: {
        values: STATUSES,
        message: 'Status must be Pending or Completed',
      },
      default: 'Pending',
    },
  },
  {
    timestamps: true,
  }
);

taskSchema.index({ userId: 1, status: 1, dueDate: 1 });
taskSchema.index({ userId: 1, priority: 1 });
taskSchema.index({ userId: 1, createdAt: -1 });

taskSchema.methods.toClientJSON = function () {
  return {
    id: this._id.toString(),
    userId: this.userId.toString(),
    title: this.title,
    description: this.description || '',
    priority: this.priority,
    dueDate: this.dueDate,
    dueTime: this.dueTime,
    status: this.status,
    createdAt: this.createdAt,
    updatedAt: this.updatedAt,
  };
};

module.exports = mongoose.model('Task', taskSchema);
module.exports.PRIORITIES = PRIORITIES;
module.exports.STATUSES = STATUSES;
