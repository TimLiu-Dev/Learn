def split_line(line):
    fields, current, quoted, i = [], "", False, 0
    while i < len(line):
        char = line[i]
        if quoted:
            if char == '"' and line[i + 1 : i + 2] == '"':
                current += '"'
                i += 1
            elif char == '"':
                quoted = False
            else:
                current += char
        elif char == '"' and not current:
            quoted = True
        elif char == ",":
            fields.append(current)
            current = ""
        else:
            current += char
        i += 1
    if quoted:
        raise ValueError("a quote is not closed")
    return [*fields, current]
