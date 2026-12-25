def split_line(line):
    return [field.strip().strip('"') for field in line.split(",")]
