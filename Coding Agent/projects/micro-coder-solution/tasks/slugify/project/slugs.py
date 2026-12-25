def slugify(title):
    result = ""
    for char in title.lower():
        if char.isascii() and char.isalnum():
            result += char
        else:
            result += "-"
    return result
