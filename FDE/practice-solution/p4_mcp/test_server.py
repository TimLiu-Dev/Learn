import asyncio

import pytest
from mcp import Client

from p4_mcp.server import build_server


def session(stock, action):
    async def run():
        async with Client(build_server(stock)) as client:
            return await action(client)

    return asyncio.run(run())


def call(stock, tool, **arguments):
    result = session(stock, lambda client: client.call_tool(tool, arguments))
    return result.is_error, " ".join(block.text for block in result.content)


def test_the_model_sees_two_described_tools():
    tools = {tool.name: tool for tool in session({}, lambda client: client.list_tools()).tools}
    assert set(tools) == {"check_stock", "reserve"}
    assert all(len(tool.description or "") > 20 for tool in tools.values())
    assert set(tools["reserve"].input_schema["required"]) == {"sku", "quantity"}


def test_check_stock():
    assert call({"PAL-1": 40}, "check_stock", sku="pal-1") == (False, "40")


def test_unknown_sku_names_the_known_ones():
    failed, text = call({"PAL-1": 40}, "check_stock", sku="PAL-7")
    assert failed and "PAL-1" in text


def test_reserve():
    stock = {"PAL-1": 40}
    assert call(stock, "reserve", sku="PAL-1", quantity=5) == (False, "Reserved 5 of PAL-1. 35 left.")
    assert stock == {"PAL-1": 35}
    assert call(stock, "reserve", sku="PAL-1", quantity=1) == (False, "Reserved 1 of PAL-1. 34 left.")
    assert call(stock, "reserve", sku="PAL-1", quantity=34) == (False, "Reserved 34 of PAL-1. 0 left.")


@pytest.mark.parametrize("quantity", [0, -5, 41])
def test_impossible_reservations_change_nothing(quantity):
    stock = {"PAL-1": 40}
    failed, text = call(stock, "reserve", sku="PAL-1", quantity=quantity)
    assert failed and "40" in text
    assert stock == {"PAL-1": 40}
