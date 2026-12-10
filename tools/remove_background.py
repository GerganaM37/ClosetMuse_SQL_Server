
import sys
from pathlib import Path
from PIL import Image
from rembg import remove


def main():
    # Проверяваме дали са подадени двата пътя
    if len(sys.argv) != 3:
        print("Usage: remove_background.py input output")
        sys.exit(1)

    input_path = Path(sys.argv[1])
    output_path = Path(sys.argv[2])

    # Проверяваме дали входната снимка съществува
    if not input_path.exists():
        print("Input image not found.")
        sys.exit(1)

    try:
        # Зареждаме снимката
        image = Image.open(input_path).convert("RGBA")

        # Премахваме фона чрез AI
        result = remove(image)

        # Създаваме папката, ако липсва
        output_path.parent.mkdir(
            parents=True,
            exist_ok=True
        )

        # Запазваме резултата като PNG с прозрачност
        result.save(output_path, format="PNG")

        print("Background removed successfully.")

    except Exception as error:
        print(f"Error: {error}")
        sys.exit(1)


if __name__ == "__main__":
    main()
