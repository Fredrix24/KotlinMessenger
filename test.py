import requests
import json

BASE = "http://localhost:8080"

print("--Регистрация--")
r = requests.post(f"{BASE}/register", json={"username": "alex", "password": "12345"})
print("Статус:", r.status_code)
print("Ответ:", r.text)

# Логин
print("\n--Авторизация--")
r = requests.post(f"{BASE}/login", json={"username": "alex", "password": "12345"})
print("Статус:", r.status_code)
print("Ответ:", r.text)

if r.status_code == 200:
    token = r.json()["token"]
    print("Токен:", token)

    # Создать сообщение
    print("\n--Создание сообщения--")
    headers = {"Authorization": f"Bearer {token}"}
    r = requests.post(f"{BASE}/messages", json={"text": "Привет мир! Как дела?"}, headers=headers)
    print("Статус:", r.status_code)
    print("Ответ:", r.text)

    # Получить все сообщения
    print("\n--Все сообщения--")
    r = requests.get(f"{BASE}/messages", headers=headers)
    print("Статус:", r.status_code)
    print("Ответ:", repr(r.text))

    try:
        messages = r.json()
        print("Сообщения:")
        for msg in messages:
            print(f"  ID: {msg['id']}, Author: {msg['author']}, Text: {msg['text']}")
    except Exception as e:
        print("Ошибки:", e)

    # Удалить сообщение
    print("\n--Удаление сообщения--")
    r = requests.delete(f"{BASE}/messages/1", headers=headers)
    print("Статус:", r.status_code)
    print("Ответ:", r.text)
else:
    print("Неудачная авторизация!")