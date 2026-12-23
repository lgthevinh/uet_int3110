interface Props {
  files: File[];
  onChange: (files: File[]) => void;
}

export function FilePicker({ files, onChange }: Props) {
  return (
    <div className="files">
      <label>
        Documents
        <input
          type="file"
          multiple
          accept=".pdf,.docx,.png,.jpg,.jpeg"
          onChange={(e) => {
            onChange([...files, ...e.target.files!]);
            e.target.value = '';
          }}
        />
      </label>
      <p className="hint">PDF, DOCX, PNG, JPEG, max 10 MB</p>
      <ul>
        {files.map((file, index) => (
          <li key={index}>
            <span>{file.name}</span>
            <button
              type="button"
              onClick={() => onChange(files.toSpliced(index, 1))}
              aria-label={`Remove ${file.name}`}
            >
              Remove
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}
