# Case Study Scenarios to discuss

## Scenario 1: Cost Allocation and Tracking
**Situation**: The company needs to track and allocate costs accurately across different Warehouses and Stores. The costs include labor, inventory, transportation, and overhead expenses.

**Task**: Discuss the challenges in accurately tracking and allocating costs in a fulfillment environment. Think about what are important considerations for this, what are previous experiences that you have you could related to this problem and elaborate some questions and considerations

**Questions you may have and considerations:**
```txt
Many costs are shared by several warehouses or stores, which makes them difficult
to allocate. For example, if one truck delivers goods to several stores,
the transport cost could be split by distance, weight, or cargo volume.
The result will depend on the rule we choose.

Before designing the system, I would ask:

- What decisions will these reports support, and how much detail is needed?
- Which costs belong to one location, and which need to be shared?
- Who approves the allocation rules, and how will the results be checked?

It is important to agree on these rules with the business. Otherwise, a report
may be calculated correctly but still give the wrong picture of a warehouse's
or store's costs. I would also keep the source amount and the allocation method
so that the result can be explained and checked against the original data.

I have worked with systems that received data from different sources, where
consistency was one of the main problems. Here, I would check that warehouse,
store, and product identifiers are stable, that the data is complete,
and that the same cost is not counted twice.
```

## Scenario 2: Cost Optimization Strategies
**Situation**: The company wants to identify and implement cost optimization strategies for its fulfillment operations. The goal is to reduce overall costs without compromising service quality.

**Task**: Discuss potential cost optimization strategies for fulfillment operations and expected outcomes from that. How would you identify, prioritize and implement these strategies?

**Questions you may have and considerations:**
```txt
I would start by looking at current costs: how much it costs to process an order,
store goods, and deliver them to a store. The amount of work matters too.
Total costs may have fallen simply because there were fewer orders.

Before choosing changes, I would ask:

- Which costs are the highest, and what causes them to increase?
- How does the workload change during the day and across seasons?
- What delivery times and product availability levels must we maintain?

Then I would consider combining deliveries with small loads, keeping popular
products closer to stores, and matching staff schedules to the workload.
For each option, I would estimate the savings, the cost of making the change,
and the possible effect on service.

I would start with a small change that is easy to measure. Afterwards, I would
compare the cost per order and service results at similar order volumes.
If there are still savings after including one-time costs, and delivery times
and product availability meet the agreed targets, I would apply the change
more widely.
```

## Scenario 3: Integration with Financial Systems
**Situation**: The Cost Control Tool needs to integrate with existing financial systems to ensure accurate and timely cost data. The integration should support real-time data synchronization and reporting.

**Task**: Discuss the importance of integrating the Cost Control Tool with financial systems. What benefits the company would have from that and how would you ensure seamless integration and data synchronization?

**Questions you may have and considerations:**
```txt
Integration helps warehouse and store managers and the finance team work with
consistent data. It reduces manual entry, makes reporting faster, and helps
people find differences in cost figures.

First, I would ask:

- What data needs to be exchanged, and which system is responsible for its accuracy?
- How quickly are updates needed: immediately, within a few minutes, or once a day?
- Who will investigate errors and differences between the systems?

Then I would agree on the data format and the identifiers for warehouses,
stores, and products. Both systems need to recognise the same objects correctly.
If fast updates are needed, events can be sent after changes are saved.

I would also include retries after failures and checks to prevent the same data
from being counted twice. Errors should be visible to the people responsible.
Regular comparisons of totals would help find missing or incorrect records,
even when the data transfer itself reported no errors.
```

## Scenario 4: Budgeting and Forecasting
**Situation**: The company needs to develop budgeting and forecasting capabilities for its fulfillment operations. The goal is to predict future costs and allocate resources effectively.

**Task**: Discuss the importance of budgeting and forecasting in fulfillment operations and what would you take into account designing a system to support accurate budgeting and forecasting?

**Questions you may have and considerations:**
```txt
Budgeting helps plan spending on staff, storage, and transport. Forecasting shows
how these costs may change, for example when demand grows or a new warehouse opens.

Before starting, I would ask:

- Who will use the forecast, and what decisions will they make with it?
- How far ahead do we need to plan: a month, a quarter, or a year?
- Do we have past cost and order data, seasonal patterns, and known price changes?
- How often should the forecast be updated?

For the first version, I would use a simple model based on past costs and
the expected number of orders. I would separate fixed costs, such as rent,
from costs that change with the workload, such as transport. I would also include
one-time costs for opening or replacing a warehouse.

The approved budget, updated forecast, and actual costs should be kept separately.
This makes it easier to see differences from the original plan and understand
the reasons. I would test the forecast using past periods, then compare it
with new actual data. A more complex calculation is worth adding only if it
clearly improves the forecast and helps people make decisions.
```

## Scenario 5: Cost Control in Warehouse Replacement
**Situation**: The company is planning to replace an existing Warehouse with a new one. The new Warehouse will reuse the Business Unit Code of the old Warehouse. The old Warehouse will be archived, but its cost history must be preserved.

**Task**: Discuss the cost control aspects of replacing a Warehouse. Why is it important to preserve cost history and how this relates to keeping the new Warehouse operation within budget?

**Questions you may have and considerations:**
```txt
When replacing a warehouse, it is important to keep its cost history. The old
warehouse should be archived, and the new one created as a separate record
with the same Business Unit Code. This allows us to compare operations and costs
before and after the replacement.

First, I would ask:

- What budget is available for moving and preparing the new warehouse?
- Which costs are expected to fall after the replacement?
- How should we handle invoices for the old warehouse that arrive after it closes?

Costs should stay linked to the warehouse they belong to. The shared business
code gives us the overall history, while separate IDs let us tell the old
warehouse's costs from the new one's.

I would track moving costs, stock transfers, and site preparation separately
from the new warehouse's regular costs. Otherwise, one-time costs could hide
savings or make the new site look more expensive to run.

After opening, I would compare actual costs with the budget and expected savings
at similar order volumes. This would help spot overspending early and check
whether the replacement delivered the expected results.
```

## Instructions for Candidates
Before starting the case study, read the [BRIEFING.md](BRIEFING.md) to quickly understand the domain, entities, business rules, and other relevant details.

**Analyze the Scenarios**: Carefully analyze each scenario and consider the tasks provided. To make informed decisions about the project's scope and ensure valuable outcomes, what key information would you seek to gather before defining the boundaries of the work? Your goal is to bridge technical aspects with business value, bringing a high level discussion; no need to deep dive.
