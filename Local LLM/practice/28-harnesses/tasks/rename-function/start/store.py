def get_data(path):
    with open(path) as file:
        return [line.strip().split(",") for line in file if line.strip()]


def get_data_size(path):
    return len(get_data(path))
