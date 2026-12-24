interface Props {
  label: string;
  files: File[];
  onChange: (files: File[]) => void;
}

export function FilePicker({ label, files, onChange }: Props) {
  return (
    <div className="files">
      <strong>{label}</strong>
      <label className="pick">
        Chọn tệp
        <input
          type="file"
          aria-label={label}
          multiple
          accept=".pdf,.docx,.png,.jpg,.jpeg"
          onChange={(e) => {
            onChange([...files, ...e.target.files!]);
            e.target.value = '';
          }}
        />
      </label>
      <p className="hint">PDF, DOCX, PNG, JPEG, tối đa 10 MB</p>
      <ul>
        {files.map((file, index) => (
          <li key={index}>
            <span>{file.name}</span>
            <button type="button" onClick={() => onChange(files.toSpliced(index, 1))} aria-label={`Xóa ${file.name}`}>
              Xóa
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}
